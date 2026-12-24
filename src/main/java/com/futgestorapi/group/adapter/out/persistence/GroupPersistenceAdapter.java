package com.futgestorapi.group.adapter.out.persistence;

import com.futgestorapi.group.adapter.out.persistence.mapper.GroupPersistenceMapper;
import com.futgestorapi.group.adapter.out.persistence.repository.FootballGroupJpaRepository;
import com.futgestorapi.group.application.port.out.LoadGroupPort;
import com.futgestorapi.group.application.port.out.SaveGroupPort; // NOVO
import com.futgestorapi.group.domain.model.FootballGroup;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ActiveGroupIdsLookup;
import com.futgestorapi.shared.tenant.GroupSummary; // NOVO
import com.futgestorapi.shared.tenant.GroupSummaryLookup; // NOVO
import org.springframework.stereotype.Component;

import java.util.Collection; // NOVO
import java.util.List;
import java.util.Map; // NOVO
import java.util.Optional;
import java.util.function.Function; // NOVO
import java.util.stream.Collectors; // NOVO

@Component
class GroupPersistenceAdapter implements LoadGroupPort, SaveGroupPort, ActiveGroupIdsLookup, GroupSummaryLookup { // NOVO

    private final FootballGroupJpaRepository repository;

    GroupPersistenceAdapter(FootballGroupJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<FootballGroup> findActiveBySlug(String slug) {
        return repository.findBySlugAndActiveTrue(slug).map(GroupPersistenceMapper::toDomain);
    }

    @Override // NOVO
    public boolean slugExists(String slug) { // NOVO
        return repository.existsBySlug(slug); // NOVO
    } // NOVO

    @Override // NOVO
    public FootballGroup save(FootballGroup group) { // NOVO
        return GroupPersistenceMapper.toDomain(repository.save(GroupPersistenceMapper.toEntity(group))); // NOVO
    } // NOVO

    @Override
    public List<GroupId> findAllActiveGroupIds() {
        return repository.findActiveIds().stream().map(GroupId::new).toList();
    }

    @Override // NOVO
    public Map<GroupId, GroupSummary> findActiveByIds(Collection<GroupId> ids) { // NOVO
        if (ids.isEmpty()) { // NOVO
            return Map.of(); // NOVO
        } // NOVO
        return repository.findByIdInAndActiveTrue(ids.stream().map(GroupId::value).distinct().toList()).stream() // NOVO
                .map(entity -> new GroupSummary(new GroupId(entity.getId()), entity.getSlug(), entity.getName())) // NOVO
                .collect(Collectors.toMap(GroupSummary::id, Function.identity())); // NOVO
    }
}
