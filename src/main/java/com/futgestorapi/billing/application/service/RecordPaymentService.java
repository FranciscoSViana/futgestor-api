package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.RecordPaymentCommand;
import com.futgestorapi.billing.application.port.in.RecordPaymentUseCase;
import com.futgestorapi.billing.application.port.out.LoadChargePort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.port.out.SaveLedgerEntryPort;
import com.futgestorapi.billing.application.result.RecordPaymentResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.ChargeId;
import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.billing.domain.model.LedgerEntryId;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.tenant.BillableMemberLookup;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class RecordPaymentService implements RecordPaymentUseCase {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private final ManagerAccess managerAccess;
    private final LoadChargePort loadChargePort;
    private final SaveChargePort saveChargePort;
    private final SaveLedgerEntryPort saveLedgerEntryPort;
    private final BillableMemberLookup billableMemberLookup;
    private final MonthClosureGuardService monthGuard; // NOVO

    public RecordPaymentService(
            ManagerAccess managerAccess, LoadChargePort loadChargePort, SaveChargePort saveChargePort,
            SaveLedgerEntryPort saveLedgerEntryPort, BillableMemberLookup billableMemberLookup,
            MonthClosureGuardService monthGuard) { // NOVO
        this.managerAccess = managerAccess;
        this.loadChargePort = loadChargePort;
        this.saveChargePort = saveChargePort;
        this.saveLedgerEntryPort = saveLedgerEntryPort;
        this.billableMemberLookup = billableMemberLookup;
        this.monthGuard = monthGuard; // NOVO
    }

    @Override
    public RecordPaymentResult execute(RecordPaymentCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        BigDecimal amount = LedgerEntry.normalize(command.amount());
        if (command.occurredOn().isAfter(LocalDate.now(ZONE))) {
            throw new BusinessRuleException("PAYMENT_IN_FUTURE", "A data do pagamento não pode ser futura.");
        }
        Instant now = Instant.now();
        return command.chargeId() == null
                ? recordCredit(command, amount, now)
                : recordAgainstCharge(command, amount, now);
    }

    private RecordPaymentResult recordCredit(RecordPaymentCommand command, BigDecimal amount, Instant now) {
        boolean memberInGroup = billableMemberLookup.findAllOf(command.groupId()).stream()
                .anyMatch(member -> member.memberId().equals(command.memberId()));
        if (!memberInGroup) {
            throw new BusinessRuleException("MEMBER_NOT_IN_GROUP", "O membro não pertence a este grupo.");
        }
        saveLedgerEntryPort.saveAll(List.of(paymentEntry(command, null, amount, now)));
        return new RecordPaymentResult(command.memberId(), null, BigDecimal.ZERO.setScale(2), amount, null, null);
    }

    private RecordPaymentResult recordAgainstCharge(RecordPaymentCommand command, BigDecimal amount, Instant now) {
        Charge charge = loadChargePort
                .findByIdAndGroupForUpdate(new ChargeId(command.chargeId()), command.groupId())
                .orElseThrow(() -> new NotFoundException("CHARGE_NOT_FOUND", "Cobrança não encontrada."));
        monthGuard.requireOpen(command.groupId(), charge.month()); // NOVO
        if (!charge.memberId().equals(command.memberId())) {
            throw new BusinessRuleException("CHARGE_MEMBER_MISMATCH", "A cobrança não pertence a este membro.");
        }
        if (charge.cancelled()) {
            throw new BusinessRuleException("CHARGE_CANCELLED", "A cobrança está cancelada.");
        }
        if (charge.outstanding().signum() == 0) {
            throw new BusinessRuleException("CHARGE_ALREADY_PAID", "A cobrança já está paga.");
        }

        BigDecimal applied = amount.min(charge.outstanding());
        BigDecimal excess = amount.subtract(applied);

        List<LedgerEntry> entries = new ArrayList<>();
        entries.add(paymentEntry(command, charge.id().value(), applied, now));
        if (excess.signum() > 0) {
            entries.add(paymentEntry(command, null, excess, now));
        }

        Charge updated = saveChargePort.save(charge.applyPayment(applied));
        saveLedgerEntryPort.saveAll(entries);
        return new RecordPaymentResult(
                command.memberId(), updated.id().value(), applied, excess, updated.status(), updated.outstanding());
    }

    private static LedgerEntry paymentEntry(
            RecordPaymentCommand command, java.util.UUID chargeId, BigDecimal amount, Instant now) {
        return LedgerEntry.payment(LedgerEntryId.newId(), command.groupId(), command.memberId(), chargeId, amount,
                command.occurredOn(), command.method(), command.note(), command.requestedBy(), now);
    }
}
