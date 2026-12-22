package com.futgestorapi.event.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record EventBillingItemResponse(
        UUID memberId, String memberName, BigDecimal total, BigDecimal paid, BigDecimal outstanding, String status) {
}
