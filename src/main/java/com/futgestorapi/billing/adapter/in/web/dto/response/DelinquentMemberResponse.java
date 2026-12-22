package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DelinquentMemberResponse(
        UUID memberId, String memberName, int overdueCharges, BigDecimal outstanding, LocalDate oldestDueDate,
        long daysLate) {
}
