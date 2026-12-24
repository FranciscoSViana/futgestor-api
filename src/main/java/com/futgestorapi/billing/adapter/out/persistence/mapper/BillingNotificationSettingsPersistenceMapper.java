package com.futgestorapi.billing.adapter.out.persistence.mapper;

import com.futgestorapi.billing.adapter.out.persistence.entity.BillingNotificationSettingsJpaEntity;
import com.futgestorapi.billing.domain.model.NotificationSettings;
import com.futgestorapi.billing.domain.model.ReminderOffsets;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

@Component
public class BillingNotificationSettingsPersistenceMapper {

    public BillingNotificationSettingsJpaEntity toEntity(NotificationSettings settings) {
        return new BillingNotificationSettingsJpaEntity(
                settings.groupId().value(), settings.groupMessageEnabled(), settings.individualMessageEnabled(),
                settings.emailEnabled(), settings.smsEnabled(), settings.offsets().toCsv(),
                settings.groupTemplate(), settings.individualTemplate(), settings.updatedAt(),
                settings.updatedBy());
    }

    public NotificationSettings toDomain(BillingNotificationSettingsJpaEntity entity) {
        return new NotificationSettings(
                new GroupId(entity.getGroupId()), entity.isGroupMessageEnabled(),
                entity.isIndividualMessageEnabled(), entity.isEmailEnabled(), entity.isSmsEnabled(),
                ReminderOffsets.parse(entity.getReminderOffsets()), entity.getGroupTemplate(),
                entity.getIndividualTemplate(), entity.getUpdatedAt(), entity.getUpdatedBy());
    }
}
