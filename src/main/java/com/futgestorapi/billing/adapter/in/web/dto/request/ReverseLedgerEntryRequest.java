package com.futgestorapi.billing.adapter.in.web.dto.request;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * {@code occurredOn} (opcional, "AAAA-MM-DD"): vazio usa a data de hoje.
 */
public record ReverseLedgerEntryRequest(LocalDate occurredOn, @Size(max = 200) String note) {
}
