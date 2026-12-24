package com.futgestorapi.billing.adapter.out.persistence;

import com.futgestorapi.billing.adapter.out.persistence.mapper.ChargePersistenceMapper;
import com.futgestorapi.billing.adapter.out.persistence.repository.ChargeJpaRepository;
import com.futgestorapi.billing.application.port.out.*;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.ChargeId;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.time.LocalDate; // NOVO
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class ChargePersistenceAdapter
        implements LoadChargePort, ListChargesPort, ListEventChargesPort, ListOverdueChargesPort, SaveChargePort { // NOVO

    private final ChargeJpaRepository repository;
    private final ChargePersistenceMapper mapper;

    ChargePersistenceAdapter(ChargeJpaRepository repository, ChargePersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<Charge> findByIdAndGroup(ChargeId id, GroupId groupId) {
        return repository.findByIdAndGroupId(id.value(), groupId.value()).map(mapper::toDomain);
    }

    @Override
    public Optional<Charge> findByIdAndGroupForUpdate(ChargeId id, GroupId groupId) {
        return repository.findForUpdate(id.value(), groupId.value()).map(mapper::toDomain);
    }

    @Override
    public List<Charge> findByGroupAndMonth(GroupId groupId, YearMonth month) {
        return repository.findByGroupIdAndReferenceMonth(groupId.value(), month.atDay(1)).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Charge> findByGroupAndMember(GroupId groupId, UUID memberId) {
        return repository.findByGroupIdAndMemberIdOrderByReferenceMonthDesc(groupId.value(), memberId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Charge> findByGroupAndEvent(GroupId groupId, UUID eventId) {
        return repository.findByGroupIdAndEventId(groupId.value(), eventId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override // NOVO
    public List<Charge> findDueBefore(GroupId groupId, LocalDate date) { // NOVO
        return repository.findByGroupIdAndCancelledFalseAndDueDateBefore(groupId.value(), date).stream() // NOVO
                .map(mapper::toDomain) // NOVO
                .toList(); // NOVO
    } // NOVO

    @Override
    public Charge save(Charge charge) {
        return mapper.toDomain(repository.save(mapper.toEntity(charge)));
    }

    @Override
    public List<Charge> saveAll(List<Charge> charges) {
        return repository.saveAll(charges.stream().map(mapper::toEntity).toList()).stream()
                .map(mapper::toDomain)
                .toList();
    }
}
