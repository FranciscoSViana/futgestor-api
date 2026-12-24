package com.futgestorapi.member.adapter.in.web.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record MemberPersonalDataResponse(
        UUID memberId,
        String fullName,
        String phone,
        String position,
        LocalDate joinedOn,
        String notes,
        String status,
        boolean anonymized,
        boolean whatsappCollectionConsent,
        Instant consentUpdatedAt,
        String accountEmail,
        List<InvitationDataResponse> invitations,
        Instant exportedAt) {

    public record InvitationDataResponse(String email, String status, Instant createdAt, Instant acceptedAt) {
    }
}
