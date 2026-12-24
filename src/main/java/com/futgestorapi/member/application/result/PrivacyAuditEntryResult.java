package com.futgestorapi.member.application.result;

import java.time.Instant;
import java.util.UUID;

public record PrivacyAuditEntryResult(
        UUID id, UUID memberId, String memberName, String action, String performedBy, Instant performedAt) {
}
