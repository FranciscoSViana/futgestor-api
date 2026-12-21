package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.ReverseLedgerEntryCommand;
import com.futgestorapi.billing.application.port.in.ReverseLedgerEntryUseCase;
import com.futgestorapi.billing.application.port.out.*;
import com.futgestorapi.billing.application.result.ReverseLedgerEntryResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@Transactional
public class ReverseLedgerEntryService implements ReverseLedgerEntryUseCase {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private final ManagerAccess managerAccess;
    private final LoadLedgerEntryPort loadLedgerEntryPort;
    private final ListLedgerEntriesPort listLedgerEntriesPort;
    private final LoadChargePort loadChargePort;
    private final SaveChargePort saveChargePort;
    private final SaveLedgerEntryPort saveLedgerEntryPort;
    private final MonthClosureGuardService monthGuard; // NOVO

    public ReverseLedgerEntryService(
            ManagerAccess managerAccess, LoadLedgerEntryPort loadLedgerEntryPort,
            ListLedgerEntriesPort listLedgerEntriesPort, LoadChargePort loadChargePort,
            SaveChargePort saveChargePort, SaveLedgerEntryPort saveLedgerEntryPort,
            MonthClosureGuardService monthGuard) { // NOVO
        this.managerAccess = managerAccess;
        this.loadLedgerEntryPort = loadLedgerEntryPort;
        this.listLedgerEntriesPort = listLedgerEntriesPort;
        this.loadChargePort = loadChargePort;
        this.saveChargePort = saveChargePort;
        this.saveLedgerEntryPort = saveLedgerEntryPort;
        this.monthGuard = monthGuard; // NOVO
    }

    @Override
    public ReverseLedgerEntryResult execute(ReverseLedgerEntryCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());

        LocalDate today = LocalDate.now(ZONE);
        LocalDate date = command.occurredOn() == null ? today : command.occurredOn();
        if (date.isAfter(today)) {
            throw new BusinessRuleException("REVERSAL_IN_FUTURE", "A data do estorno não pode ser futura.");
        }

        LedgerEntry original = loadLedgerEntryPort
                .findByIdAndGroup(new LedgerEntryId(command.entryId()), command.groupId())
                .orElseThrow(() -> new NotFoundException("LEDGER_ENTRY_NOT_FOUND", "Lançamento não encontrado."));
        // Sem data informada, o estorno vale na data do próprio lançamento quando ela é posterior a hoje
        // (ex.: crédito inicial lançado antes da data de corte).
        LocalDate reversalDate = command.occurredOn() == null && date.isBefore(original.occurredOn())
                ? original.occurredOn()
                : date;
        LedgerEntry reversal = LedgerEntry.reversalOf(
                LedgerEntryId.newId(), original, reversalDate, command.note(), command.requestedBy(), Instant.now());
        if (loadLedgerEntryPort.isReversed(original.id())) {
            throw new BusinessRuleException("ENTRY_ALREADY_REVERSED", "Este lançamento já foi estornado.");
        }

        return original.chargeId() == null ? reverseCredit(original, reversal) : reverseOnCharge(original, reversal);
    }

    private ReverseLedgerEntryResult reverseCredit(LedgerEntry original, LedgerEntry reversal) {
        var balance = MemberCredit.balance(
                listLedgerEntriesPort.findByGroupAndMember(original.groupId(), original.memberId()));
        if (balance.compareTo(original.amount()) < 0) {
            throw new BusinessRuleException("REVERSAL_EXCEEDS_CREDIT",
                    "O crédito deste pagamento já foi usado. Estorne antes o abate nas cobranças.");
        }
        saveLedgerEntryPort.saveAll(List.of(reversal));
        return new ReverseLedgerEntryResult(
                reversal.id().value(), original.id().value(), original.memberId(), original.amount(),
                null, null, null);
    }

    private ReverseLedgerEntryResult reverseOnCharge(LedgerEntry original, LedgerEntry reversal) {
        Charge charge = loadChargePort
                .findByIdAndGroupForUpdate(new ChargeId(original.chargeId()), original.groupId())
                .orElseThrow(() -> new NotFoundException("CHARGE_NOT_FOUND", "Cobrança não encontrada."));
        monthGuard.requireOpen(original.groupId(), charge.month()); // NOVO
        Charge updated = saveChargePort.save(charge.reversePayment(original.amount()));
        saveLedgerEntryPort.saveAll(List.of(reversal));
        return new ReverseLedgerEntryResult(
                reversal.id().value(), original.id().value(), original.memberId(), original.amount(),
                updated.id().value(), updated.status(), updated.outstanding());
    }
}
