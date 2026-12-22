package com.futgestorapi.billing.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Dívida vencida de um membro numa data: quanto está em aberto e há quantos dias a cobrança mais antiga venceu.
 */
public record MemberDebt(
        UUID memberId, int overdueCharges, BigDecimal outstanding, LocalDate oldestDueDate, long daysLate) {
}
