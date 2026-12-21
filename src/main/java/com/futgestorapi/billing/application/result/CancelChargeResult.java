package com.futgestorapi.billing.application.result;

import com.futgestorapi.billing.domain.model.ChargeStatus;

import java.util.UUID;

public record CancelChargeResult(UUID chargeId, ChargeStatus status) {
}
