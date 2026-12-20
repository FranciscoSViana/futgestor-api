package com.futgestorapi.plan.adapter.in.web.dto.request;

import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record DeactivateSurchargeRequest(
        @NotNull @Pattern(regexp = YearMonthWebMapper.PATTERN) String fromMonth) {
}
