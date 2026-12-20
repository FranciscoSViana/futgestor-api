package com.futgestorapi.plan.adapter.in.web.dto.request;

import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * {@code recurring=false} cobra só no {@code firstMonth}; {@code true} repete todo mês até ser inativado.
 */
public record CreateSurchargeRequest(
        @NotBlank @Size(min = 2, max = 80) String name,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotNull @Pattern(regexp = YearMonthWebMapper.PATTERN) String firstMonth,
        @NotNull Boolean recurring) {
}
