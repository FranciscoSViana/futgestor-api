package com.futgestorapi.billing.adapter.out.persistence;

import com.futgestorapi.billing.adapter.out.persistence.entity.MemberMonthSettingJpaEntity;
import com.futgestorapi.billing.adapter.out.persistence.mapper.MemberMonthSettingPersistenceMapper;
import com.futgestorapi.billing.adapter.out.persistence.repository.MemberMonthSettingJpaRepository;
import com.futgestorapi.billing.application.port.out.ListMemberMonthSettingsPort;
import com.futgestorapi.billing.application.port.out.SaveMemberMonthSettingPort;
import com.futgestorapi.billing.domain.model.MemberMonthSetting;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Component
class MemberMonthSettingPersistenceAdapter implements ListMemberMonthSettingsPort, SaveMemberMonthSettingPort {

    private final MemberMonthSettingJpaRepository repository;
    private final MemberMonthSettingPersistenceMapper mapper;

    MemberMonthSettingPersistenceAdapter(
            MemberMonthSettingJpaRepository repository, MemberMonthSettingPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public List<MemberMonthSetting> findByGroupAndMonth(GroupId groupId, YearMonth month) {
        return repository.findByGroupIdAndReferenceMonth(groupId.value(), month.atDay(1)).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public MemberMonthSetting save(GroupId groupId, YearMonth month, MemberMonthSetting setting) {
        UUID id = repository
                .findByGroupIdAndMemberIdAndReferenceMonth(groupId.value(), setting.memberId(), month.atDay(1))
                .map(MemberMonthSettingJpaEntity::getId)
                .orElseGet(UUID::randomUUID);
        return mapper.toDomain(repository.save(mapper.toEntity(id, groupId, month, setting)));
    }
}
