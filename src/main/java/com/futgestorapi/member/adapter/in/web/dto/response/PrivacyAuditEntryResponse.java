package com.futgestorapi.member.adapter.in.web.dto.response;

import java.time.Instant;
import java.util.UUID;

public record PrivacyAuditEntryResponse(
        UUID id, UUID memberId, String memberName, String action, String performedBy, Instant performedAt) {
}
