package com.futgestorapi.plan.adapter.out.persistence;

import com.futgestorapi.plan.adapter.out.persistence.mapper.MonthlyFeePlanPersistenceMapper;
import com.futgestorapi.plan.adapter.out.persistence.repository.MonthlyFeePlanJpaRepository;
import com.futgestorapi.plan.application.port.out.LoadMonthlyFeePlanPort;
import com.futgestorapi.plan.application.port.out.SaveMonthlyFeePlanPort;
import com.futgestorapi.plan.domain.model.MonthlyFeePlan;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class MonthlyFeePlanPersistenceAdapter implements LoadMonthlyFeePlanPort, SaveMonthlyFeePlanPort {

    private final MonthlyFeePlanJpaRepository repository;

    MonthlyFeePlanPersistenceAdapter(MonthlyFeePlanJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<MonthlyFeePlan> findByGroup(GroupId groupId) {
        return repository.findById(groupId.value()).map(MonthlyFeePlanPersistenceMapper::toDomain);
    }

    @Override
    public MonthlyFeePlan save(MonthlyFeePlan plan) {
        return MonthlyFeePlanPersistenceMapper.toDomain(
                repository.save(MonthlyFeePlanPersistenceMapper.toEntity(plan)));
    }
}
