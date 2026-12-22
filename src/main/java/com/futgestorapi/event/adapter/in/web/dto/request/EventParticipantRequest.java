package com.futgestorapi.event.adapter.in.web.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * {@code weight} é opcional (padrão 1,00): 0 é isento, 2 paga o dobro.
 */
public record EventParticipantRequest(
        @NotNull UUID memberId,
        @DecimalMin("0.00") @DecimalMax("10.00") @Digits(integer = 2, fraction = 2) BigDecimal weight) {
}
