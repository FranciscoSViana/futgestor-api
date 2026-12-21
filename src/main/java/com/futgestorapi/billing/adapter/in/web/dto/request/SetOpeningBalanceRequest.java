package com.futgestorapi.billing.adapter.in.web.dto.request;

import com.futgestorapi.billing.domain.model.OpeningBalanceType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * {@code type}: DEBT (o membro deve) ou CREDIT (o membro tem a receber). {@code cutoffDate}: primeiro dia de um mês,
 * no formato "AAAA-MM-DD". {@code amount} é sempre positivo, com no máximo duas casas decimais.
 */
public record SetOpeningBalanceRequest(
        @NotNull UUID memberId,
        @NotNull OpeningBalanceType type,
        @NotNull BigDecimal amount,
        @NotNull LocalDate cutoffDate,
        @Size(max = 120) String note) {
}
