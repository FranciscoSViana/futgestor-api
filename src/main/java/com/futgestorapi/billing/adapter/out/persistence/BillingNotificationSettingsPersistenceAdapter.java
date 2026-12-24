package com.futgestorapi.billing.adapter.out.persistence;

import com.futgestorapi.billing.adapter.out.persistence.mapper.BillingNotificationSettingsPersistenceMapper;
import com.futgestorapi.billing.adapter.out.persistence.repository.BillingNotificationSettingsJpaRepository;
import com.futgestorapi.billing.application.port.out.LoadNotificationSettingsPort;
import com.futgestorapi.billing.application.port.out.SaveNotificationSettingsPort;
import com.futgestorapi.billing.domain.model.NotificationSettings;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class BillingNotificationSettingsPersistenceAdapter
        implements LoadNotificationSettingsPort, SaveNotificationSettingsPort {

    private final BillingNotificationSettingsJpaRepository repository;
    private final BillingNotificationSettingsPersistenceMapper mapper;

    BillingNotificationSettingsPersistenceAdapter(
            BillingNotificationSettingsJpaRepository repository,
            BillingNotificationSettingsPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<NotificationSettings> findByGroup(GroupId groupId) {
        return repository.findById(groupId.value()).map(mapper::toDomain);
    }

    @Override
    public NotificationSettings save(NotificationSettings settings) {
        return mapper.toDomain(repository.save(mapper.toEntity(settings)));
    }
}
