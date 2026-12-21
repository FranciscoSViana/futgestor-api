package com.futgestorapi.billing.application.command;

import com.futgestorapi.billing.domain.model.PaymentMethod;
import com.futgestorapi.shared.domain.model.GroupId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * {@code chargeId} nulo = pagamento sem cobrança (crédito do membro).
 */
public record RecordPaymentCommand(
        GroupId groupId, UUID memberId, UUID chargeId, BigDecimal amount, LocalDate occurredOn,
        PaymentMethod method, String note, String requestedBy) {

    public RecordPaymentCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(occurredOn, "occurredOn");
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }
}
