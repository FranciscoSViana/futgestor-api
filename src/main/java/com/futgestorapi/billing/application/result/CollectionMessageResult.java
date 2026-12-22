package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.util.UUID;

public record CollectionMessageResult(UUID memberId, String memberName, BigDecimal outstanding, String text) {
}
