package com.futgestorapi.billing.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * {@code chargeDifference}: cobrar a diferença de quem já pagou. {@code adjustmentDueDate} (opcional, "AAAA-MM-DD"):
 * vencimento dos ajustes; vazio usa o vencimento da cobrança original.
 */
public record RegenerateMonthChargesRequest(@NotNull Boolean chargeDifference, LocalDate adjustmentDueDate) {
}
