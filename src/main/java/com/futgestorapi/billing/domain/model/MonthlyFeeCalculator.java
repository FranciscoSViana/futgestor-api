package com.futgestorapi.billing.domain.model;

import com.futgestorapi.billing.domain.exception.InvalidChargeDataException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Valor da mensalidade de um membro em um mês, conforme o tratamento escolhido.
 */
public final class MonthlyFeeCalculator {

    private MonthlyFeeCalculator() {
    }

    /**
     * Dias cobráveis do mês para quem entrou em {@code joinedOn}: o mês inteiro se entrou antes, o resto do mês
     * (incluindo o dia da entrada) se entrou nele, e zero se entrou depois.
     */
    public static int billableDays(LocalDate joinedOn, YearMonth month) {
        if (joinedOn == null) {
            throw new InvalidChargeDataException("A data de entrada é obrigatória");
        }
        YearMonth joinedMonth = YearMonth.from(joinedOn);
        if (joinedMonth.isBefore(month)) {
            return month.lengthOfMonth();
        }
        if (joinedMonth.isAfter(month)) {
            return 0;
        }
        return month.lengthOfMonth() - joinedOn.getDayOfMonth() + 1;
    }

    /**
     * @param treatment tratamento já resolvido (não pode ser {@code DEFAULT})
     * @return o valor com escala 2; zero quando isento
     */
    public static BigDecimal amountFor(
            BigDecimal monthlyFee, MonthTreatment treatment, int billableDays, int daysInMonth) {
        if (monthlyFee == null || monthlyFee.signum() <= 0) {
            throw new InvalidChargeDataException("A mensalidade deve ser positiva");
        }
        if (treatment == null || treatment == MonthTreatment.DEFAULT) {
            throw new InvalidChargeDataException("O tratamento do mês deve estar definido");
        }
        BigDecimal fee = monthlyFee.setScale(2, RoundingMode.HALF_UP);
        return switch (treatment) {
            case EXEMPT -> BigDecimal.ZERO.setScale(2);
            case FULL -> fee;
            case PRORATED -> {
                if (daysInMonth < 28 || daysInMonth > 31 || billableDays < 0 || billableDays > daysInMonth) {
                    throw new InvalidChargeDataException("Dias cobráveis inválidos para o mês");
                }
                yield fee.multiply(BigDecimal.valueOf(billableDays))
                        .divide(BigDecimal.valueOf(daysInMonth), 2, RoundingMode.HALF_UP);
            }
            case DEFAULT -> throw new InvalidChargeDataException("O tratamento do mês deve estar definido");
        };
    }
}
