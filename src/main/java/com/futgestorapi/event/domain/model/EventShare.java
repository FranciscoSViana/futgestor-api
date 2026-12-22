package com.futgestorapi.event.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Quanto um participante paga do evento, já arredondado em centavos.
 */
public record EventShare(UUID memberId, BigDecimal amount) {
}
