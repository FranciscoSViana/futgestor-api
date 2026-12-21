package com.futgestorapi.billing.adapter.in.web.dto.request;

import com.futgestorapi.billing.domain.model.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * {@code chargeId} vazio registra o valor como crédito do membro. {@code amount} aceita no máximo duas casas
 * decimais; o excedente sobre a cobrança vira crédito. {@code occurredOn} no formato "AAAA-MM-DD".
 */
public record RecordPaymentRequest(
        @NotNull UUID memberId,
        UUID chargeId,
        @NotNull BigDecimal amount,
        @NotNull LocalDate occurredOn,
        @NotNull PaymentMethod method,
        @Size(max = 200) String note) {
}
