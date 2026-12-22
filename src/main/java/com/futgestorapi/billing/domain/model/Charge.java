package com.futgestorapi.billing.domain.model;

import com.futgestorapi.billing.domain.exception.InvalidChargeDataException;
import com.futgestorapi.billing.domain.exception.InvalidChargeStateException;
import com.futgestorapi.shared.domain.model.GroupId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

/**
 * Cobrança de um membro em um mês. Cobrança com qualquer pagamento nunca tem as linhas alteradas: uma diferença
 * vira uma cobrança de ajuste ({@code adjustsChargeId} preenchido), que só tem linhas do tipo ajuste. Cobrança de
 * rateio de evento ({@code eventId} preenchido) só tem linhas de evento e não entra na mensalidade do mês.
 */
public record Charge(
        ChargeId id,
        GroupId groupId,
        UUID memberId,
        YearMonth month,
        LocalDate dueDate,
        List<ChargeLine> lines,
        BigDecimal paidAmount,
        boolean cancelled,
        ChargeId adjustsChargeId,
        UUID eventId) { // NOVO

    public Charge {
        if (id == null || groupId == null || memberId == null || month == null || dueDate == null) {
            throw new InvalidChargeDataException("A cobrança exige id, grupo, membro, mês e vencimento");
        }
        if (lines == null || lines.isEmpty()) {
            throw new InvalidChargeDataException("A cobrança precisa de ao menos uma linha");
        }
        lines = List.copyOf(lines);
        if (paidAmount == null || paidAmount.signum() < 0) {
            throw new InvalidChargeDataException("O valor pago não pode ser negativo");
        }
        paidAmount = paidAmount.setScale(2, RoundingMode.HALF_UP);
        boolean onlyAdjustments = lines.stream().allMatch(line -> line.kind() == ChargeKind.ADJUSTMENT);
        boolean anyAdjustment = lines.stream().anyMatch(line -> line.kind() == ChargeKind.ADJUSTMENT);
        if (adjustsChargeId != null && !onlyAdjustments) {
            throw new InvalidChargeDataException("Cobrança de ajuste só pode ter linhas de ajuste");
        }
        if (adjustsChargeId == null && anyAdjustment) {
            throw new InvalidChargeDataException("Linha de ajuste exige cobrança de ajuste ligada à original");
        }

        boolean anyOpening = lines.stream().anyMatch(line -> line.kind() == ChargeKind.OPENING);
        boolean onlyOpening = lines.stream().allMatch(line -> line.kind() == ChargeKind.OPENING);

        if (anyOpening && !onlyOpening) {
            throw new InvalidChargeDataException("Saldo inicial não pode ser misturado com outras linhas");
        }

        boolean anyEvent = lines.stream().anyMatch(line -> line.kind() == ChargeKind.EVENT); // NOVO
        boolean onlyEvent = lines.stream().allMatch(line -> line.kind() == ChargeKind.EVENT); // NOVO
        if (eventId != null && !onlyEvent) { // NOVO
            throw new InvalidChargeDataException("Cobrança de evento só pode ter linhas de evento"); // NOVO
        } // NOVO
        if (eventId == null && anyEvent) { // NOVO
            throw new InvalidChargeDataException("Linha de evento exige cobrança ligada ao evento"); // NOVO
        } // NOVO
        if (eventId != null && adjustsChargeId != null) { // NOVO
            throw new InvalidChargeDataException("Cobrança de evento não pode ser de ajuste"); // NOVO
        } // NOVO
    }

    /**
     * Mantém compatível quem cria cobranças que não são de evento.
     */
    public Charge( // NOVO
                   ChargeId id, GroupId groupId, UUID memberId, YearMonth month, LocalDate dueDate, // NOVO
                   List<ChargeLine> lines, BigDecimal paidAmount, boolean cancelled, ChargeId adjustsChargeId) { // NOVO
        this(id, groupId, memberId, month, dueDate, lines, paidAmount, cancelled, adjustsChargeId, null); // NOVO
    } // NOVO

    public static Charge issue(
            GroupId groupId, UUID memberId, YearMonth month, LocalDate dueDate, List<ChargeLine> lines) {
        return new Charge(ChargeId.newId(), groupId, memberId, month, dueDate, lines, BigDecimal.ZERO, false, null,
                null); // NOVO
    }

    /**
     * Parte de um membro no rateio de um evento: cobrança de uma linha só, ligada ao evento.
     */
    public static Charge forEvent( // NOVO
                                   GroupId groupId, UUID memberId, YearMonth month, LocalDate dueDate, UUID eventId, String description, // NOVO
                                   BigDecimal amount) { // NOVO
        if (eventId == null) { // NOVO
            throw new InvalidChargeDataException("A cobrança de evento exige o evento"); // NOVO
        } // NOVO
        return new Charge(ChargeId.newId(), groupId, memberId, month, dueDate, // NOVO
                List.of(ChargeLine.event(eventId, description, amount)), BigDecimal.ZERO, false, null, eventId); // NOVO
    } // NOVO

    /**
     * Cobrança da diferença de uma cobrança já paga (total ou parcialmente), a pedido do gestor.
     */
    public static Charge adjustmentFor(Charge original, String description, BigDecimal difference, LocalDate dueDate) {
        if (original.cancelled()) {
            throw new InvalidChargeStateException("Não é possível ajustar uma cobrança cancelada");
        }
        if (original.adjustsChargeId() != null) {
            throw new InvalidChargeStateException("Não é possível ajustar uma cobrança de ajuste");
        }
        if (original.eventId() != null) { // NOVO
            throw new InvalidChargeStateException("Não é possível ajustar uma cobrança de evento"); // NOVO
        } // NOVO
        if (difference == null || difference.signum() <= 0) {
            throw new InvalidChargeDataException("A diferença a cobrar deve ser positiva");
        }
        return new Charge(
                ChargeId.newId(),
                original.groupId(),
                original.memberId(),
                original.month(),
                dueDate,
                List.of(ChargeLine.adjustment(description, difference)),
                BigDecimal.ZERO,
                false,
                original.id(),
                null); // NOVO
    }

    /**
     * Dívida de saldo inicial: cobrança de uma linha só, no mês anterior à data de corte.
     */
    public static Charge openingBalance(
            GroupId groupId, UUID memberId, YearMonth month, LocalDate dueDate, String description,
            BigDecimal amount) {
        return issue(groupId, memberId, month, dueDate, List.of(ChargeLine.openingBalance(description, amount)));
    }

    public boolean isOpeningBalance() {
        return lines.stream().anyMatch(line -> line.kind() == ChargeKind.OPENING);
    }

    public boolean isEventCharge() { // NOVO
        return eventId != null; // NOVO
    } // NOVO

    public BigDecimal total() {
        return lines.stream().map(ChargeLine::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal outstanding() {
        BigDecimal remaining = total().subtract(paidAmount);
        return remaining.signum() < 0 ? BigDecimal.ZERO.setScale(2) : remaining;
    }

    public boolean hasAnyPayment() {
        return paidAmount.signum() > 0;
    }

    public ChargeStatus status() {
        if (cancelled) {
            return ChargeStatus.CANCELLED;
        }
        if (!hasAnyPayment()) {
            return ChargeStatus.OPEN;
        }
        return paidAmount.compareTo(total()) >= 0 ? ChargeStatus.PAID : ChargeStatus.PARTIALLY_PAID;
    }

    /**
     * Recalcula as linhas. Só vale para cobrança sem pagamento e que não seja de ajuste nem de evento.
     */
    public Charge replaceLines(List<ChargeLine> newLines) {
        if (cancelled) {
            throw new InvalidChargeStateException("Cobrança cancelada não pode ser recalculada");
        }
        if (isOpeningBalance()) {
            throw new InvalidChargeStateException("Saldo inicial não é recalculado");
        }
        if (eventId != null) { // NOVO
            throw new InvalidChargeStateException("Cobrança de evento não é recalculada"); // NOVO
        } // NOVO
        if (hasAnyPayment()) {
            throw new InvalidChargeStateException("Cobrança com pagamento não pode ter as linhas alteradas");
        }
        if (adjustsChargeId != null) {
            throw new InvalidChargeStateException("Cobrança de ajuste não é recalculada");
        }
        return new Charge(id, groupId, memberId, month, dueDate, newLines, paidAmount, false, null, null); // NOVO
    }

    public Charge changeDueDate(LocalDate newDueDate) {
        if (cancelled) {
            throw new InvalidChargeStateException("Cobrança cancelada não tem vencimento a alterar");
        }
        if (status() == ChargeStatus.PAID) {
            throw new InvalidChargeStateException("Cobrança já paga não tem vencimento a alterar");
        }
        return new Charge(id, groupId, memberId, month, newDueDate, lines, paidAmount, false, adjustsChargeId,
                eventId); // NOVO
    }

    public Charge cancel() {
        if (cancelled) {
            throw new InvalidChargeStateException("A cobrança já está cancelada");
        }
        if (hasAnyPayment()) {
            throw new InvalidChargeStateException("Cobrança com pagamento não pode ser cancelada");
        }
        return new Charge(id, groupId, memberId, month, dueDate, lines, paidAmount, true, adjustsChargeId,
                eventId); // NOVO
    }

    /**
     * Aplica um pagamento até o saldo da cobrança. Nunca ultrapassa o total: o excedente é crédito do membro.
     */
    public Charge applyPayment(BigDecimal amount) {
        if (cancelled) {
            throw new InvalidChargeStateException("Cobrança cancelada não recebe pagamento");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidChargeDataException("O pagamento deve ser positivo");
        }
        if (amount.compareTo(outstanding()) > 0) {
            throw new InvalidChargeDataException("O pagamento excede o saldo da cobrança");
        }
        return new Charge(id, groupId, memberId, month, dueDate, lines, paidAmount.add(amount), false,
                adjustsChargeId, eventId); // NOVO
    }

    /**
     * Desfaz parte do valor pago (estorno). Não pode estornar mais do que foi pago.
     */
    public Charge reversePayment(BigDecimal amount) {
        if (cancelled) {
            throw new InvalidChargeStateException("Cobrança cancelada não tem pagamento a estornar");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidChargeDataException("O estorno deve ser positivo");
        }
        if (amount.compareTo(paidAmount) > 0) {
            throw new InvalidChargeDataException("O estorno excede o valor pago da cobrança");
        }
        return new Charge(id, groupId, memberId, month, dueDate, lines, paidAmount.subtract(amount), false,
                adjustsChargeId, eventId); // NOVO
    }
}
