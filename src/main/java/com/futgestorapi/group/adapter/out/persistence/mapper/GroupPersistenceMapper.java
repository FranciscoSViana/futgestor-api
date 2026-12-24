package com.futgestorapi.group.adapter.out.persistence.mapper;

import com.futgestorapi.group.adapter.out.persistence.entity.FootballGroupJpaEntity;
import com.futgestorapi.group.domain.model.FootballGroup;
import com.futgestorapi.group.domain.model.GroupBranding;
import com.futgestorapi.shared.domain.model.GroupId;

public final class GroupPersistenceMapper {

    private GroupPersistenceMapper() {
    }

    public static FootballGroup toDomain(FootballGroupJpaEntity entity) {
        return new FootballGroup(
                new GroupId(entity.getId()),
                entity.getSlug(),
                entity.getName(),
                entity.isActive(),
                entity.getFoundedYear() == null ? null : entity.getFoundedYear().intValue(),
                new GroupBranding(
                        entity.getLogoUrl(),
                        entity.getPrimaryColor(),
                        entity.getSecondaryColor(),
                        entity.getAccentColor()));
    }
}
