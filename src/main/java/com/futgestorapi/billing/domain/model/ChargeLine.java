package com.futgestorapi.billing.domain.model;

import com.futgestorapi.billing.domain.exception.InvalidChargeDataException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * Uma linha da cobrança. {@code sourceId} identifica a origem (por exemplo, o acréscimo ou o evento) e pode ser
 * nulo. Todo valor é positivo; isenções não geram linha.
 */
public record ChargeLine(ChargeKind kind, String description, UUID sourceId, BigDecimal amount) {

    private static final int MAX_DESCRIPTION = 120;

    public ChargeLine {
        if (kind == null) {
            throw new InvalidChargeDataException("O tipo da linha é obrigatório");
        }
        if (description == null || description.isBlank()) {
            throw new InvalidChargeDataException("A descrição da linha é obrigatória");
        }
        description = description.strip();
        if (description.length() > MAX_DESCRIPTION) {
            throw new InvalidChargeDataException("A descrição da linha excede " + MAX_DESCRIPTION + " caracteres");
        }
        if (amount == null) {
            throw new InvalidChargeDataException("O valor da linha é obrigatório");
        }
        amount = amount.setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() <= 0) {
            throw new InvalidChargeDataException("O valor da linha deve ser positivo");
        }
    }

    public static ChargeLine monthlyFee(String description, BigDecimal amount) {
        return new ChargeLine(ChargeKind.MONTHLY_FEE, description, null, amount);
    }

    public static ChargeLine surcharge(UUID surchargeId, String description, BigDecimal amount) {
        return new ChargeLine(ChargeKind.SURCHARGE, description, surchargeId, amount);
    }

    public static ChargeLine adjustment(String description, BigDecimal amount) {
        return new ChargeLine(ChargeKind.ADJUSTMENT, description, null, amount);
    }

    public static ChargeLine openingBalance(String description, BigDecimal amount) {
        return new ChargeLine(ChargeKind.OPENING, description, null, amount);
    }

    public static ChargeLine event(UUID eventId, String description, BigDecimal amount) { // NOVO
        return new ChargeLine(ChargeKind.EVENT, description, eventId, amount); // NOVO
    } // NOVO
}
