package com.futgestorapi.billing.adapter.out.persistence;

import com.futgestorapi.billing.adapter.out.persistence.mapper.BillingSettingsPersistenceMapper;
import com.futgestorapi.billing.adapter.out.persistence.repository.BillingSettingsJpaRepository;
import com.futgestorapi.billing.application.port.out.LoadBillingSettingsPort;
import com.futgestorapi.billing.application.port.out.SaveBillingSettingsPort;
import com.futgestorapi.billing.domain.model.BillingSettings;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class BillingSettingsPersistenceAdapter implements LoadBillingSettingsPort, SaveBillingSettingsPort {

    private final BillingSettingsJpaRepository repository;
    private final BillingSettingsPersistenceMapper mapper;

    BillingSettingsPersistenceAdapter(
            BillingSettingsJpaRepository repository, BillingSettingsPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<BillingSettings> findByGroup(GroupId groupId) {
        return repository.findById(groupId.value()).map(mapper::toDomain);
    }

    @Override
    public BillingSettings save(BillingSettings settings) {
        return mapper.toDomain(repository.save(mapper.toEntity(settings)));
    }
}
