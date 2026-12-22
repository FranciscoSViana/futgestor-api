package com.futgestorapi.event.application.result;

import java.math.BigDecimal;
import java.util.UUID;

public record EventShareResult(UUID memberId, String memberName, BigDecimal weight, BigDecimal amount) {
}
