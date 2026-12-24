package com.futgestorapi.event.adapter.out.persistence;

import com.futgestorapi.event.adapter.out.persistence.mapper.EventPersistenceMapper;
import com.futgestorapi.event.adapter.out.persistence.repository.EventJpaRepository;
import com.futgestorapi.event.application.port.out.DeleteEventPort; // NOVO
import com.futgestorapi.event.application.port.out.ListEventsPort;
import com.futgestorapi.event.application.port.out.LoadEventPort;
import com.futgestorapi.event.application.port.out.SaveEventPort;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventId;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
class EventPersistenceAdapter implements SaveEventPort, LoadEventPort, ListEventsPort, DeleteEventPort { // NOVO

    private final EventJpaRepository repository;
    private final EventPersistenceMapper mapper;

    EventPersistenceAdapter(EventJpaRepository repository, EventPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Event save(Event event) {
        return mapper.toDomain(repository.save(mapper.toEntity(event)));
    }

    @Override
    public Optional<Event> findByIdAndGroup(EventId id, GroupId groupId) {
        return repository.findByIdAndGroupId(id.value(), groupId.value()).map(mapper::toDomain);
    }

    @Override
    public List<Event> findByGroup(GroupId groupId) {
        return repository.findByGroupIdOrderByEventDateDesc(groupId.value()).stream()
                .map(mapper::toDomain)
                .toList();
    }

    // NOVO
    @Override
    public void deleteByIdAndGroup(EventId id, GroupId groupId) {
        repository.findByIdAndGroupId(id.value(), groupId.value()).ifPresent(repository::delete);
    }
}
