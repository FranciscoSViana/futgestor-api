package com.futgestorapi.billing.application.result;

import com.futgestorapi.billing.domain.model.ChargeKind;

import java.math.BigDecimal;

public record ChargeLineResult(ChargeKind kind, String description, BigDecimal amount) {
}
