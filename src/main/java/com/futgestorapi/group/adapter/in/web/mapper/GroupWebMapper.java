package com.futgestorapi.group.adapter.in.web.mapper;

import com.futgestorapi.group.adapter.in.web.dto.response.GroupBrandingResponse;
import com.futgestorapi.group.adapter.in.web.dto.response.GroupColorsResponse;
import com.futgestorapi.group.domain.model.FootballGroup;

public final class GroupWebMapper {

    private GroupWebMapper() {
    }

    public static GroupBrandingResponse toBrandingResponse(FootballGroup group) {
        return new GroupBrandingResponse(
                group.slug(),
                group.name(),
                group.foundedYear(),
                group.branding().logoUrl(),
                new GroupColorsResponse(
                        group.branding().primaryColor(),
                        group.branding().secondaryColor(),
                        group.branding().accentColor()));
    }
}
