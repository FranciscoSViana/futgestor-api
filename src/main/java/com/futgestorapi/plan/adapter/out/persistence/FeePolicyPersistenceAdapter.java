package com.futgestorapi.plan.adapter.out.persistence;

import com.futgestorapi.plan.adapter.out.persistence.mapper.FeePolicyPersistenceMapper;
import com.futgestorapi.plan.adapter.out.persistence.repository.FeePolicyJpaRepository;
import com.futgestorapi.plan.application.port.out.LoadFeePolicyPort;
import com.futgestorapi.plan.application.port.out.SaveFeePolicyPort;
import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class FeePolicyPersistenceAdapter implements LoadFeePolicyPort, SaveFeePolicyPort {

    private final FeePolicyJpaRepository repository;

    FeePolicyPersistenceAdapter(FeePolicyJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<FeePolicy> findByGroup(GroupId groupId) {
        return repository.findById(groupId.value()).map(FeePolicyPersistenceMapper::toDomain);
    }

    @Override
    public FeePolicy save(FeePolicy policy) {
        return FeePolicyPersistenceMapper.toDomain(repository.save(FeePolicyPersistenceMapper.toEntity(policy)));
    }
}
