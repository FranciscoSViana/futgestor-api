package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.ImportOpeningBalancesCommand;
import com.futgestorapi.billing.application.port.in.ImportOpeningBalancesUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.port.out.SaveLedgerEntryPort;
import com.futgestorapi.billing.application.result.ImportOpeningBalancesResult;
import com.futgestorapi.billing.application.result.ImportRowErrorResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.BillableMemberLookup;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Importa saldos iniciais de um CSV: tudo ou nada, com prévia. A prévia (confirm = false) não grava nada; a
 * confirmação revalida o arquivo inteiro e grava numa transação só. Se o mês da dívida inicial estiver fechado,
 * cada linha de dívida vira erro (MONTH_CLOSED).
 */
@Service
@Transactional
public class ImportOpeningBalancesService implements ImportOpeningBalancesUseCase {

    private static final int MAX_BYTES = 512 * 1024;
    private static final String DEFAULT_NOTE = "Saldo inicial";
    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final ManagerAccess managerAccess;
    private final BillableMemberLookup billableMemberLookup;
    private final ListChargesPort listChargesPort;
    private final SaveChargePort saveChargePort;
    private final ListLedgerEntriesPort listLedgerEntriesPort;
    private final SaveLedgerEntryPort saveLedgerEntryPort;
    private final MonthClosureGuardService monthGuard; // NOVO

    public ImportOpeningBalancesService(
            ManagerAccess managerAccess, BillableMemberLookup billableMemberLookup, ListChargesPort listChargesPort,
            SaveChargePort saveChargePort, ListLedgerEntriesPort listLedgerEntriesPort,
            SaveLedgerEntryPort saveLedgerEntryPort, MonthClosureGuardService monthGuard) { // NOVO
        this.managerAccess = managerAccess;
        this.billableMemberLookup = billableMemberLookup;
        this.listChargesPort = listChargesPort;
        this.saveChargePort = saveChargePort;
        this.listLedgerEntriesPort = listLedgerEntriesPort;
        this.saveLedgerEntryPort = saveLedgerEntryPort;
        this.monthGuard = monthGuard; // NOVO
    }

    @Override
    public ImportOpeningBalancesResult execute(ImportOpeningBalancesCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        LocalDate cutoff = command.cutoffDate();
        if (cutoff.getDayOfMonth() != 1) {
            throw new BusinessRuleException("OPENING_CUTOFF_NOT_MONTH_START",
                    "A data de corte deve ser o primeiro dia de um mês.");
        }
        byte[] content = command.content();
        if (content.length == 0) {
            throw new BusinessRuleException("IMPORT_FILE_EMPTY", "O arquivo está vazio.");
        }
        if (content.length > MAX_BYTES) {
            throw new BusinessRuleException("IMPORT_FILE_TOO_LARGE", "O arquivo excede " + (MAX_BYTES / 1024) + " KB.");
        }
        String hash = sha256(content);
        if (command.confirm() && !hash.equalsIgnoreCase(command.expectedSha256() == null ? "" : command.expectedSha256().trim())) {
            throw new BusinessRuleException("IMPORT_FILE_CHANGED",
                    "O arquivo é diferente do que foi validado na prévia. Faça a prévia de novo.");
        }

        OpeningBalanceCsvContent parsed = OpeningBalanceCsvParser.parse(decode(content));
        List<ImportRowErrorResult> errors = new ArrayList<>();
        parsed.errors().forEach(error -> errors.add(new ImportRowErrorResult(error.line(), error.code(), error.message())));
        if (parsed.rows().isEmpty() && errors.isEmpty()) {
            errors.add(new ImportRowErrorResult(0, "IMPORT_NO_ROWS", "O arquivo não tem nenhuma linha com saldo."));
        }

        GroupId group = command.groupId();
        Set<UUID> membersInGroup = billableMemberLookup.findAllOf(group).stream()
                .map(BillableMember::memberId)
                .collect(Collectors.toSet());
        YearMonth month = OpeningBalanceRules.referenceMonth(cutoff);
        boolean debtMonthClosed = monthGuard.isClosed(group, month); // NOVO
        Instant now = Instant.now();

        Set<UUID> seen = new HashSet<>();
        List<Charge> charges = new ArrayList<>();
        List<LedgerEntry> entries = new ArrayList<>();
        BigDecimal totalDebt = ZERO;
        BigDecimal totalCredit = ZERO;

        for (OpeningBalanceCsvRow row : parsed.rows()) {
            if (!seen.add(row.memberId())) {
                errors.add(new ImportRowErrorResult(row.line(), "IMPORT_DUPLICATE_MEMBER",
                        "O membro aparece mais de uma vez no arquivo."));
                continue;
            }
            if (!membersInGroup.contains(row.memberId())) {
                errors.add(new ImportRowErrorResult(row.line(), "MEMBER_NOT_IN_GROUP",
                        "O membro não pertence a este grupo."));
                continue;
            }
            List<Charge> memberCharges = listChargesPort.findByGroupAndMember(group, row.memberId());
            List<LedgerEntry> memberEntries = listLedgerEntriesPort.findByGroupAndMember(group, row.memberId());
            if (OpeningBalanceRules.hasOpeningBalance(memberCharges, memberEntries)) {
                errors.add(new ImportRowErrorResult(row.line(), "OPENING_BALANCE_ALREADY_SET",
                        "Este membro já tem saldo inicial."));
                continue;
            }
            String note = row.note() == null ? DEFAULT_NOTE : row.note();
            if (row.type() == OpeningBalanceType.DEBT) {
                if (debtMonthClosed) { // NOVO
                    errors.add(new ImportRowErrorResult(row.line(), MonthClosureGuardService.MONTH_CLOSED,
                            "O mês " + month + " está fechado. Reabra o mês antes de importar dívidas."));
                    continue;
                }
                if (OpeningBalanceRules.monthAlreadyBilled(memberCharges, month)) {
                    errors.add(new ImportRowErrorResult(row.line(), "OPENING_MONTH_ALREADY_BILLED",
                            "O membro já tem cobrança no mês anterior ao corte (" + month + ")."));
                    continue;
                }
                charges.add(Charge.openingBalance(group, row.memberId(), month, cutoff, note, row.amount()));
                totalDebt = totalDebt.add(row.amount());
            } else {
                entries.add(LedgerEntry.openingCredit(LedgerEntryId.newId(), group, row.memberId(), row.amount(),
                        cutoff, note, command.requestedBy(), now));
                totalCredit = totalCredit.add(row.amount());
            }
        }

        errors.sort(Comparator.comparingInt(ImportRowErrorResult::line).thenComparing(ImportRowErrorResult::code));
        boolean valid = errors.isEmpty();
        boolean confirmed = false;
        if (valid && command.confirm()) {
            if (!charges.isEmpty()) {
                saveChargePort.saveAll(charges);
            }
            if (!entries.isEmpty()) {
                saveLedgerEntryPort.saveAll(entries);
            }
            confirmed = true;
        }
        return new ImportOpeningBalancesResult(valid, confirmed, hash, parsed.rows().size(), parsed.skipped(),
                charges.size(), entries.size(), totalDebt, totalCredit, errors);
    }

    /**
     * UTF-8 (com ou sem BOM); se os bytes não forem UTF-8 válido, assume Windows-1252 (o "CSV" do Excel pt-BR).
     */
    private static String decode(byte[] bytes) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException exception) {
            text = new String(bytes, WINDOWS_1252);
        }
        return text.startsWith("\uFEFF") ? text.substring(1) : text;
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 indisponível", exception);
        }
    }
}
