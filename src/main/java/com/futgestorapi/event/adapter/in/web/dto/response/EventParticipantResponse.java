package com.futgestorapi.event.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record EventParticipantResponse(UUID memberId, String memberName, BigDecimal weight) {
}
