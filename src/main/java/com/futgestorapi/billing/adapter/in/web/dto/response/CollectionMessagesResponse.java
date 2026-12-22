package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CollectionMessagesResponse(
        LocalDate asOf, List<Integer> offsets, boolean allOverdue, int memberCount, BigDecimal totalOutstanding,
        String groupMessage, List<CollectionMessageResponse> individualMessages) {
}
