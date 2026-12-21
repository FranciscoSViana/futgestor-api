package com.futgestorapi.billing.domain.model;

import com.futgestorapi.billing.domain.exception.InvalidChargeDataException;

import java.util.Objects;
import java.util.UUID;

/**
 * Decisão do gestor para um membro em um mês: tratamento da mensalidade, vencimento próprio e,
 * quando proporcional, quantos dias cobrar (ex.: mês de saída ou de volta de licença).
 */
public record MemberMonthSetting(UUID memberId, MonthTreatment treatment, Integer dueDay, Integer billableDays) {

    public MemberMonthSetting {
        Objects.requireNonNull(memberId, "memberId");
        treatment = treatment == null ? MonthTreatment.DEFAULT : treatment;
        if (dueDay != null) {
            DueDateRule.requireValidDay(dueDay);
        }
        if (billableDays != null) {
            if (billableDays < 1 || billableDays > 31) {
                throw new InvalidChargeDataException("Os dias cobrados devem estar entre 1 e 31.");
            }
            if (treatment != MonthTreatment.PRORATED) {
                throw new InvalidChargeDataException("Dias cobrados só se aplicam ao tratamento proporcional.");
            }
        }
    }

    public static MemberMonthSetting standard(UUID memberId) {
        return new MemberMonthSetting(memberId, MonthTreatment.DEFAULT, null, null);
    }
}
