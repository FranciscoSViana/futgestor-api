package com.futgestorapi.event.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record EventShareResponse(UUID memberId, String memberName, BigDecimal weight, BigDecimal amount) {
}
