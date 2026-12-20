package com.futgestorapi.venue.adapter.in.web.dto.request;

import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * {@code effectiveFrom} (opcional, "AAAA-MM") é o mês em que a locação passa a valer; padrão = mês atual.
 */
public record CreateVenueRequest(
        @NotBlank @Size(min = 2, max = 80) String name,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal monthlyRent,
        @Pattern(regexp = YearMonthWebMapper.PATTERN) String effectiveFrom) {
}
