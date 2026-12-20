package com.futgestorapi.plan.adapter.in.web.dto.response;

import java.util.UUID;

/**
 * Meses no formato "AAAA-MM"; {@code until} e {@code reason} podem ser nulos.
 */
public record FeeExemptionResponse(
        UUID id, UUID memberId, String from, String until, String reason, boolean activeNow) {
}
