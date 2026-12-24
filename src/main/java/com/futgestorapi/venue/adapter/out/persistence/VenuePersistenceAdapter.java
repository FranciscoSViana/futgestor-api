package com.futgestorapi.venue.adapter.out.persistence;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.venue.adapter.out.persistence.mapper.VenuePersistenceMapper;
import com.futgestorapi.venue.adapter.out.persistence.repository.VenueJpaRepository;
import com.futgestorapi.venue.application.port.out.ListVenuesPort;
import com.futgestorapi.venue.application.port.out.LoadVenuePort;
import com.futgestorapi.venue.application.port.out.SaveVenuePort;
import com.futgestorapi.venue.domain.model.Venue;
import com.futgestorapi.venue.domain.model.VenueId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
class VenuePersistenceAdapter implements LoadVenuePort, ListVenuesPort, SaveVenuePort {

    private final VenueJpaRepository repository;

    VenuePersistenceAdapter(VenueJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Venue> findByIdAndGroup(VenueId id, GroupId groupId) {
        return repository.findByIdAndGroupId(id.value(), groupId.value()).map(VenuePersistenceMapper::toDomain);
    }

    @Override
    public List<Venue> findByGroup(GroupId groupId) {
        return repository.findByGroupIdOrderByNameAsc(groupId.value()).stream()
                .map(VenuePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Venue save(Venue venue) {
        return VenuePersistenceMapper.toDomain(repository.save(VenuePersistenceMapper.toEntity(venue)));
    }
}
