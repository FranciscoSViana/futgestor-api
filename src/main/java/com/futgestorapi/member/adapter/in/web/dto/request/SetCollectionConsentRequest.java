package com.futgestorapi.member.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotNull;

public record SetCollectionConsentRequest(@NotNull(message = "Informe se o membro autoriza.") Boolean whatsapp) {
}
