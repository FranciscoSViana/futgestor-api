package com.futgestorapi.billing.adapter.out.persistence.mapper;

import com.futgestorapi.billing.adapter.out.persistence.entity.BillingSettingsJpaEntity;
import com.futgestorapi.billing.domain.model.BillingSettings;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

@Component
public class BillingSettingsPersistenceMapper {

    public BillingSettingsJpaEntity toEntity(BillingSettings settings) {
        return new BillingSettingsJpaEntity(settings.groupId().value(), settings.dueDay());
    }

    public BillingSettings toDomain(BillingSettingsJpaEntity entity) {
        return new BillingSettings(new GroupId(entity.getGroupId()), entity.getDueDay());
    }
}
