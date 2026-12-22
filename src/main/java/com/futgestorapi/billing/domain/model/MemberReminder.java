package com.futgestorapi.billing.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * O que um membro tem a acertar na data do lembrete: quantas cobranças, quanto e o vencimento mais antigo.
 */
public record MemberReminder(UUID memberId, int charges, BigDecimal outstanding, LocalDate earliestDue) {
}
