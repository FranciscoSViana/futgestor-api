package com.futgestorapi.billing.application.command;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * Quanto um membro deve pagar de um evento.
 */
public record EventChargeShareCommand(UUID memberId, BigDecimal amount) {

    public EventChargeShareCommand {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(amount, "amount");
    }
}
