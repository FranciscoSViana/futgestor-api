package com.futgestorapi.event.adapter.in.web.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * {@code type}: BARBECUE, MATCH, SOCIAL ou OTHER. {@code date} no formato "AAAA-MM-DD".
 */
public record SaveEventRequest(
        @NotBlank String type,
        @NotBlank @Size(max = 80) String title,
        @NotNull LocalDate date,
        @Size(max = 120) String location,
        @Size(max = 500) String notes,
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal totalCost) {
}
