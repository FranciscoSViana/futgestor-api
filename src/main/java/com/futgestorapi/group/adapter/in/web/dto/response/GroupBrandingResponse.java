package com.futgestorapi.group.adapter.in.web.dto.response;

public record GroupBrandingResponse(
        String slug,
        String name,
        Integer foundedYear,
        String logoUrl,
        GroupColorsResponse colors) {
}
