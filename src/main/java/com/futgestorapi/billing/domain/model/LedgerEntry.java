package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Lançamento imutável do ledger. O valor é sempre positivo; o efeito no saldo do membro vem do tipo
 * (pagamento soma, estorno subtrai). Nunca se altera um lançamento: corrige-se com outro lançamento.
 */
public record LedgerEntry(
        LedgerEntryId id,
        GroupId groupId,
        UUID memberId,
        UUID chargeId,
        LedgerEntryKind kind,
        BigDecimal amount,
        LocalDate occurredOn,
        PaymentMethod method,
        String note,
        UUID reversesEntryId,
        String recordedBy,
        Instant recordedAt) {

    private static final BigDecimal LIMIT = new BigDecimal("10000000000");
    private static final int NOTE_MAX = 200;

    public LedgerEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(occurredOn, "occurredOn");
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(recordedAt, "recordedAt");

        if (recordedBy == null || recordedBy.isBlank()) {
            throw new BusinessRuleException("LEDGER_RECORDER_REQUIRED", "Quem registrou o lançamento é obrigatório.");
        }

        amount = normalize(amount);
        note = normalizeNote(note);

        if (kind != LedgerEntryKind.REVERSAL && reversesEntryId != null) {
            throw new BusinessRuleException("LEDGER_INVALID_LINK", "Somente estorno pode apontar outro lançamento.");
        }
        if (kind == LedgerEntryKind.REVERSAL && reversesEntryId == null) {
            throw new BusinessRuleException("LEDGER_INVALID_LINK", "Estorno precisa apontar o lançamento que desfaz.");
        }
        if (kind == LedgerEntryKind.CREDIT_APPLICATION && chargeId == null) {
            throw new BusinessRuleException("LEDGER_INVALID_LINK", "Abate de crédito precisa de uma cobrança.");
        }
        if (kind == LedgerEntryKind.OPENING_CREDIT && chargeId != null) {
            throw new BusinessRuleException("LEDGER_INVALID_LINK", "Crédito inicial não pode ter cobrança.");
        }
    }

    public static LedgerEntry payment(
            LedgerEntryId id, GroupId groupId, UUID memberId, UUID chargeId, BigDecimal amount,
            LocalDate occurredOn, PaymentMethod method, String note, String recordedBy, Instant recordedAt) {
        return new LedgerEntry(id, groupId, memberId, chargeId, LedgerEntryKind.PAYMENT, amount, occurredOn,
                method, note, null, recordedBy, recordedAt);
    }

    /**
     * Abate de crédito do membro numa cobrança: consome crédito e conta como pago na cobrança.
     */
    public static LedgerEntry creditApplication(
            LedgerEntryId id, GroupId groupId, UUID memberId, UUID chargeId, BigDecimal amount,
            LocalDate occurredOn, String recordedBy, Instant recordedAt) {
        return new LedgerEntry(id, groupId, memberId, chargeId, LedgerEntryKind.CREDIT_APPLICATION, amount,
                occurredOn, PaymentMethod.OTHER, "Abate automático de crédito", null, recordedBy, recordedAt);
    }

    /**
     * Crédito inicial do membro na data de corte: entra no saldo de crédito, sem cobrança.
     */
    public static LedgerEntry openingCredit(
            LedgerEntryId id, GroupId groupId, UUID memberId, BigDecimal amount, LocalDate occurredOn,
            String note, String recordedBy, Instant recordedAt) {
        return new LedgerEntry(id, groupId, memberId, null, LedgerEntryKind.OPENING_CREDIT, amount, occurredOn,
                PaymentMethod.OTHER, note, null, recordedBy, recordedAt);
    }

    /**
     * Estorno total de um pagamento ou de um abate de crédito: copia grupo, membro, cobrança, valor e forma do original.
     */
    public static LedgerEntry reversalOf(
            LedgerEntryId id, LedgerEntry original, LocalDate occurredOn, String note,
            String recordedBy, Instant recordedAt) {
        if (original.kind() == LedgerEntryKind.REVERSAL) {
            throw new BusinessRuleException("LEDGER_ENTRY_NOT_REVERSIBLE", "Um estorno não pode ser estornado.");
        }
        if (occurredOn != null && occurredOn.isBefore(original.occurredOn())) {
            throw new BusinessRuleException("LEDGER_REVERSAL_BEFORE_PAYMENT",
                    "O estorno não pode ser anterior ao pagamento.");
        }
        return new LedgerEntry(id, original.groupId(), original.memberId(), original.chargeId(),
                LedgerEntryKind.REVERSAL, original.amount(), occurredOn, original.method(), note,
                original.id().value(), recordedBy, recordedAt);
    }

    /**
     * Efeito no saldo pago do membro: positivo para pagamento, negativo para estorno.
     */
    public BigDecimal signedAmount() {
        return kind == LedgerEntryKind.REVERSAL ? amount.negate() : amount;
    }

    public static BigDecimal normalize(BigDecimal value) {
        if (value == null) {
            throw new BusinessRuleException("LEDGER_INVALID_AMOUNT", "O valor é obrigatório.");
        }
        BigDecimal scaled;
        try {
            scaled = value.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new BusinessRuleException("LEDGER_INVALID_AMOUNT", "O valor deve ter no máximo duas casas decimais.");
        }
        if (scaled.signum() <= 0 || scaled.compareTo(LIMIT) >= 0) {
            throw new BusinessRuleException("LEDGER_INVALID_AMOUNT", "O valor deve ser positivo e dentro do limite.");
        }
        return scaled;
    }

    private static String normalizeNote(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > NOTE_MAX) {
            throw new BusinessRuleException("LEDGER_NOTE_TOO_LONG",
                    "A observação aceita no máximo " + NOTE_MAX + " caracteres.");
        }
        return trimmed;
    }

    @Override
    public String toString() {
        return "LedgerEntry[id=" + id.value() + ", kind=" + kind + ", amount=" + amount
                + ", occurredOn=" + occurredOn + ", method=" + method + "]";
    }
}
