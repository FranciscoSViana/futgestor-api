package com.futgestorapi.member.application.result;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Tudo o que o sistema guarda de identificável sobre o membro neste grupo (exportação LGPD).
 * Os lançamentos financeiros ficam de fora: guardam só valores e datas ligados ao id do membro.
 */
public record MemberPersonalDataResult(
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
        List<InvitationDataResult> invitations,
        Instant exportedAt) {

    public record InvitationDataResult(String email, String status, Instant createdAt, Instant acceptedAt) {
    }
}
