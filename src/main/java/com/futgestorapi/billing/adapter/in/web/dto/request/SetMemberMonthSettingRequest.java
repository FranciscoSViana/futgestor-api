package com.futgestorapi.billing.adapter.in.web.dto.request;

import com.futgestorapi.billing.domain.model.MonthTreatment;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * {@code dueDay} (opcional): dia de vencimento deste membro neste mês. {@code billableDays} (opcional): dias
 * cobrados no tratamento proporcional.
 */
public record SetMemberMonthSettingRequest(
        @NotNull MonthTreatment treatment,
        @Min(1) @Max(28) Integer dueDay,
        @Min(1) @Max(31) Integer billableDays) {
}
