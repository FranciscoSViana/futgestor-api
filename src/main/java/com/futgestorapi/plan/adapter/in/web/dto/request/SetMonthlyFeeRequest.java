package com.futgestorapi.plan.adapter.in.web.dto.request;

import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

/**
 * {@code effectiveFrom} nulo = mês atual. O reajuste vale dali para frente.
 */
public record SetMonthlyFeeRequest(
        @Pattern(regexp = YearMonthWebMapper.PATTERN) String effectiveFrom,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount) {
}
