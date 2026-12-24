package com.futgestorapi.member.application.result;

import java.util.UUID;

public record CollectionConsentResult(UUID memberId, boolean whatsapp) {
}
