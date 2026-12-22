package com.futgestorapi.event.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.UUID;

/**
 * Participante de um evento. O peso define a parte dele no rateio: 1,00 é a parte normal, 0 é isento e
 * 2,00 paga o dobro. Peso ausente vale 1,00.
 */
public record EventParticipant(UUID memberId, BigDecimal weight) {

    public static final BigDecimal MAX_WEIGHT = new BigDecimal("10.00");

    public EventParticipant {
        Objects.requireNonNull(memberId, "memberId");
        weight = (weight == null ? BigDecimal.ONE : weight).setScale(2, RoundingMode.HALF_UP);
        if (weight.signum() < 0 || weight.compareTo(MAX_WEIGHT) > 0) {
            throw new BusinessRuleException("EVENT_WEIGHT_INVALID", "O peso do participante deve ficar entre 0 e 10");
        }
    }
}
