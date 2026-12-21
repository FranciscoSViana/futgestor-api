package com.futgestorapi.billing.domain.model;

import com.futgestorapi.billing.domain.exception.InvalidChargeDataException;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Dia de vencimento: dia 31 em mês curto vira o último dia do mês.
 */
public final class DueDateRule {

    public static final int MIN_DAY = 1;
    public static final int MAX_DAY = 31;

    private DueDateRule() {
    }

    public static int requireValidDay(int day) {
        if (day < MIN_DAY || day > MAX_DAY) {
            throw new InvalidChargeDataException("O dia de vencimento deve estar entre 1 e 31");
        }
        return day;
    }

    public static LocalDate dueDate(YearMonth month, int day) {
        requireValidDay(day);
        return month.atDay(Math.min(day, month.lengthOfMonth()));
    }
}
