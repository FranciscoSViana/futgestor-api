package com.futgestorapi.identity.adapter.in.web.dto.request;

import jakarta.validation.constraints.Pattern;

/**
 * Canal opcional; sem ele vale MANUAL (o gestor recebe o link e o repassa).
 */
public record IssuePasswordResetRequest(
        @Pattern(regexp = "MANUAL|EMAIL|WHATSAPP|TELEGRAM", message = "Canal inválido.")
        String channel) {
}
