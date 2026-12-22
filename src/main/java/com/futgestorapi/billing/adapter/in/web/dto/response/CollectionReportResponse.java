package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record CollectionReportResponse(
        String from, String to, BigDecimal billed, BigDecimal paid, BigDecimal outstanding,
        List<CollectionMonthResponse> months) {
}
