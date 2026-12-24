package com.futgestorapi.billing.adapter.out.persistence;

import com.futgestorapi.billing.adapter.out.persistence.entity.MonthClosureJpaEntity;
import com.futgestorapi.billing.adapter.out.persistence.mapper.MonthClosurePersistenceMapper;
import com.futgestorapi.billing.adapter.out.persistence.repository.MonthClosureEventJpaRepository;
import com.futgestorapi.billing.adapter.out.persistence.repository.MonthClosureJpaRepository;
import com.futgestorapi.billing.application.port.out.ListMonthClosureEventsPort;
import com.futgestorapi.billing.application.port.out.LoadMonthClosurePort;
import com.futgestorapi.billing.application.port.out.SaveMonthClosurePort;
import com.futgestorapi.billing.domain.model.MonthClosure;
import com.futgestorapi.billing.domain.model.MonthClosureEvent;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Component
class MonthClosurePersistenceAdapter
        implements LoadMonthClosurePort, SaveMonthClosurePort, ListMonthClosureEventsPort {

    private final MonthClosureJpaRepository closureRepository;
    private final MonthClosureEventJpaRepository eventRepository;
    private final MonthClosurePersistenceMapper mapper;

    MonthClosurePersistenceAdapter(
            MonthClosureJpaRepository closureRepository, MonthClosureEventJpaRepository eventRepository,
            MonthClosurePersistenceMapper mapper) {
        this.closureRepository = closureRepository;
        this.eventRepository = eventRepository;
        this.mapper = mapper;
    }

    @Override
    public Optional<MonthClosure> find(GroupId groupId, YearMonth month) {
        return closureRepository.findByGroupIdAndReferenceMonth(groupId.value(), month.toString())
                .map(mapper::toClosure);
    }

    @Override
    public List<MonthClosure> findByGroup(GroupId groupId) {
        return closureRepository.findByGroupId(groupId.value()).stream().map(mapper::toClosure).toList();
    }

    @Override
    public void save(MonthClosure closure, MonthClosureEvent event) {
        MonthClosureJpaEntity entity = closureRepository
                .findByGroupIdAndReferenceMonth(closure.groupId().value(), closure.month().toString())
                .map(existing -> {
                    existing.apply(closure.status().name(), closure.changedAt(), closure.changedBy(),
                            closure.reason());
                    return existing;
                })
                .orElseGet(() -> mapper.toClosureEntity(closure));
        closureRepository.save(entity);
        eventRepository.save(mapper.toEventEntity(event));
    }

    @Override
    public List<MonthClosureEvent> findEventsByGroup(GroupId groupId) {
        return eventRepository.findByGroupIdOrderByPerformedAtDesc(groupId.value()).stream()
                .map(mapper::toEvent)
                .toList();
    }
}
