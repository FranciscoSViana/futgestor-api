package com.futgestorapi.member.adapter.in.web.dto.response;

import java.util.UUID;

public record CollectionConsentResponse(UUID memberId, boolean whatsapp) {
}
