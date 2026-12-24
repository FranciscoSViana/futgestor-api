package com.futgestorapi.plan.adapter.out.persistence;

import com.futgestorapi.plan.adapter.out.persistence.mapper.SurchargePersistenceMapper;
import com.futgestorapi.plan.adapter.out.persistence.repository.SurchargeJpaRepository;
import com.futgestorapi.plan.application.port.out.ListSurchargesPort;
import com.futgestorapi.plan.application.port.out.LoadSurchargePort;
import com.futgestorapi.plan.application.port.out.SaveSurchargePort;
import com.futgestorapi.plan.domain.model.Surcharge;
import com.futgestorapi.plan.domain.model.SurchargeId;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
class SurchargePersistenceAdapter implements LoadSurchargePort, ListSurchargesPort, SaveSurchargePort {

    private final SurchargeJpaRepository repository;

    SurchargePersistenceAdapter(SurchargeJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Surcharge> findByIdAndGroup(SurchargeId id, GroupId groupId) {
        return repository.findByIdAndGroupId(id.value(), groupId.value()).map(SurchargePersistenceMapper::toDomain);
    }

    @Override
    public List<Surcharge> findByGroup(GroupId groupId) {
        return repository.findByGroupIdOrderByFirstMonthAscNameAsc(groupId.value()).stream()
                .map(SurchargePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Surcharge save(Surcharge surcharge) {
        return SurchargePersistenceMapper.toDomain(repository.save(SurchargePersistenceMapper.toEntity(surcharge)));
    }
}
