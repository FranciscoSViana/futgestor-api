package com.futgestorapi.event.adapter.in.web.dto.response;

import java.math.BigDecimal;

public record BillEventResponse(int chargesCreated, BigDecimal totalCharged) {
}
