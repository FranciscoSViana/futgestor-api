package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DelinquentMemberResult(
        UUID memberId, String memberName, int overdueCharges, BigDecimal outstanding, LocalDate oldestDueDate,
        long daysLate) {
}
