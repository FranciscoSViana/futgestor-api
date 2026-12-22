package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record CollectionMessageResponse(UUID memberId, String memberName, BigDecimal outstanding, String text) {
}
