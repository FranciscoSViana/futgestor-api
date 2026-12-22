package com.futgestorapi.event.application.result;

import java.math.BigDecimal;
import java.util.UUID;

public record EventBillingItemResult(
        UUID memberId, String memberName, BigDecimal total, BigDecimal paid, BigDecimal outstanding, String status) {
}
