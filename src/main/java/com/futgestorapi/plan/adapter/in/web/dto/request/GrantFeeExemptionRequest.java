package com.futgestorapi.plan.adapter.in.web.dto.request;

import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * {@code until} nulo = isenção sem data de término.
 */
public record GrantFeeExemptionRequest(
        @NotNull UUID memberId,
        @NotNull @Pattern(regexp = YearMonthWebMapper.PATTERN) String from,
        @Pattern(regexp = YearMonthWebMapper.PATTERN) String until,
        @Size(max = 200) String reason) {
}
