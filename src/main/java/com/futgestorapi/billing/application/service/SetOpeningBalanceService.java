package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.SetOpeningBalanceCommand;
import com.futgestorapi.billing.application.port.in.SetOpeningBalanceUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.port.out.SaveLedgerEntryPort;
import com.futgestorapi.billing.application.result.SetOpeningBalanceResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.tenant.BillableMemberLookup;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Saldo inicial de um membro na data de corte do grupo. Dívida vira uma cobrança no mês anterior ao corte, com
 * vencimento no corte; crédito vira um lançamento de crédito do membro (abatido nas próximas cobranças).
 * Um saldo inicial por membro.
 */
@Service
@Transactional
public class SetOpeningBalanceService implements SetOpeningBalanceUseCase {

    private static final String DEFAULT_NOTE = "Saldo inicial";

    private final ManagerAccess managerAccess;
    private final BillableMemberLookup billableMemberLookup;
    private final ListChargesPort listChargesPort;
    private final SaveChargePort saveChargePort;
    private final ListLedgerEntriesPort listLedgerEntriesPort;
    private final SaveLedgerEntryPort saveLedgerEntryPort;

    public SetOpeningBalanceService(
            ManagerAccess managerAccess, BillableMemberLookup billableMemberLookup, ListChargesPort listChargesPort,
            SaveChargePort saveChargePort, ListLedgerEntriesPort listLedgerEntriesPort,
            SaveLedgerEntryPort saveLedgerEntryPort) {
        this.managerAccess = managerAccess;
        this.billableMemberLookup = billableMemberLookup;
        this.listChargesPort = listChargesPort;
        this.saveChargePort = saveChargePort;
        this.listLedgerEntriesPort = listLedgerEntriesPort;
        this.saveLedgerEntryPort = saveLedgerEntryPort;
    }

    @Override
    public SetOpeningBalanceResult execute(SetOpeningBalanceCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        BigDecimal amount = LedgerEntry.normalize(command.amount());
        LocalDate cutoff = command.cutoffDate();
        if (cutoff.getDayOfMonth() != 1) {
            throw new BusinessRuleException("OPENING_CUTOFF_NOT_MONTH_START",
                    "A data de corte deve ser o primeiro dia de um mês.");
        }
        boolean memberInGroup = billableMemberLookup.findAllOf(command.groupId()).stream()
                .anyMatch(member -> member.memberId().equals(command.memberId()));
        if (!memberInGroup) {
            throw new BusinessRuleException("MEMBER_NOT_IN_GROUP", "O membro não pertence a este grupo.");
        }

        List<Charge> charges = listChargesPort.findByGroupAndMember(command.groupId(), command.memberId());
        List<LedgerEntry> entries = listLedgerEntriesPort.findByGroupAndMember(command.groupId(), command.memberId());
        if (hasOpeningBalance(charges, entries)) {
            throw new BusinessRuleException("OPENING_BALANCE_ALREADY_SET",
                    "Este membro já tem saldo inicial. Corrija com estorno ou pagamento, não com novo saldo.");
        }

        String note = command.note() == null || command.note().isBlank() ? DEFAULT_NOTE : command.note().trim();
        return command.type() == OpeningBalanceType.DEBT
                ? registerDebt(command, amount, note, charges)
                : registerCredit(command, amount, note);
    }

    private SetOpeningBalanceResult registerDebt(
            SetOpeningBalanceCommand command, BigDecimal amount, String note, List<Charge> charges) {
        YearMonth month = YearMonth.from(command.cutoffDate()).minusMonths(1);
        boolean monthAlreadyBilled = charges.stream()
                .anyMatch(charge -> charge.adjustsChargeId() == null && charge.month().equals(month));
        if (monthAlreadyBilled) {
            throw new BusinessRuleException("OPENING_MONTH_ALREADY_BILLED",
                    "O membro já tem cobrança no mês anterior ao corte (" + month + ").");
        }
        Charge saved = saveChargePort.save(Charge.openingBalance(
                command.groupId(), command.memberId(), month, command.cutoffDate(), note, amount));
        return new SetOpeningBalanceResult(
                command.memberId(), OpeningBalanceType.DEBT, amount, saved.id().value(), null, month,
                command.cutoffDate());
    }

    private SetOpeningBalanceResult registerCredit(SetOpeningBalanceCommand command, BigDecimal amount, String note) {
        LedgerEntry entry = LedgerEntry.openingCredit(
                LedgerEntryId.newId(), command.groupId(), command.memberId(), amount, command.cutoffDate(), note,
                command.requestedBy(), Instant.now());
        saveLedgerEntryPort.saveAll(List.of(entry));
        return new SetOpeningBalanceResult(
                command.memberId(), OpeningBalanceType.CREDIT, amount, null, entry.id().value(), null,
                command.cutoffDate());
    }

    private static boolean hasOpeningBalance(List<Charge> charges, List<LedgerEntry> entries) {
        boolean openingCharge = charges.stream().anyMatch(Charge::isOpeningBalance);
        Set<UUID> reversed = entries.stream()
                .filter(entry -> entry.kind() == LedgerEntryKind.REVERSAL)
                .map(LedgerEntry::reversesEntryId)
                .collect(Collectors.toSet());
        boolean openingCredit = entries.stream()
                .anyMatch(entry -> entry.kind() == LedgerEntryKind.OPENING_CREDIT
                        && !reversed.contains(entry.id().value()));
        return openingCharge || openingCredit;
    }
}
