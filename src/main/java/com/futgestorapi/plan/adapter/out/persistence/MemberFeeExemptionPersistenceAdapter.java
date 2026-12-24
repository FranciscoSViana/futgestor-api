package com.futgestorapi.plan.adapter.out.persistence;

import com.futgestorapi.plan.adapter.out.persistence.mapper.MemberFeeExemptionPersistenceMapper;
import com.futgestorapi.plan.adapter.out.persistence.repository.MemberFeeExemptionJpaRepository;
import com.futgestorapi.plan.application.port.out.ListFeeExemptionsPort;
import com.futgestorapi.plan.application.port.out.LoadFeeExemptionPort;
import com.futgestorapi.plan.application.port.out.SaveFeeExemptionPort;
import com.futgestorapi.plan.domain.model.ExemptionId;
import com.futgestorapi.plan.domain.model.MemberFeeExemption;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
class MemberFeeExemptionPersistenceAdapter
        implements LoadFeeExemptionPort, ListFeeExemptionsPort, SaveFeeExemptionPort {

    private final MemberFeeExemptionJpaRepository repository;

    MemberFeeExemptionPersistenceAdapter(MemberFeeExemptionJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<MemberFeeExemption> findByIdAndGroup(ExemptionId id, GroupId groupId) {
        return repository
                .findByIdAndGroupId(id.value(), groupId.value())
                .map(MemberFeeExemptionPersistenceMapper::toDomain);
    }

    @Override
    public List<MemberFeeExemption> findByGroup(GroupId groupId) {
        return repository.findByGroupIdOrderByFromMonthAsc(groupId.value()).stream()
                .map(MemberFeeExemptionPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public MemberFeeExemption save(MemberFeeExemption exemption) {
        return MemberFeeExemptionPersistenceMapper.toDomain(
                repository.save(MemberFeeExemptionPersistenceMapper.toEntity(exemption)));
    }
}
