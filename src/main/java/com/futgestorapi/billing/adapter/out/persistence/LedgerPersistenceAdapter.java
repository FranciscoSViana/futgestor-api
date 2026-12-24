package com.futgestorapi.billing.adapter.out.persistence;

import com.futgestorapi.billing.adapter.out.persistence.mapper.LedgerPersistenceMapper;
import com.futgestorapi.billing.adapter.out.persistence.repository.LedgerEntryJpaRepository;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesByPeriodPort; // NOVO
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.port.out.LoadLedgerEntryPort;
import com.futgestorapi.billing.application.port.out.SaveLedgerEntryPort;
import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.billing.domain.model.LedgerEntryId;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.time.Instant; // NOVO
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class LedgerPersistenceAdapter
        implements SaveLedgerEntryPort, ListLedgerEntriesPort, LoadLedgerEntryPort,
        ListLedgerEntriesByPeriodPort { // NOVO

    private final LedgerEntryJpaRepository repository;

    LedgerPersistenceAdapter(LedgerEntryJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<LedgerEntry> saveAll(List<LedgerEntry> entries) {
        return repository.saveAll(entries.stream().map(LedgerPersistenceMapper::toEntity).toList()).stream()
                .map(LedgerPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<LedgerEntry> findByGroupAndMember(GroupId groupId, UUID memberId) {
        return repository
                .findByGroupIdAndMemberIdOrderByOccurredOnDescRecordedAtDesc(groupId.value(), memberId).stream()
                .map(LedgerPersistenceMapper::toDomain)
                .toList();
    }

    @Override // NOVO
    public List<LedgerEntry> findRecordedBetween(GroupId groupId, Instant from, Instant to) { // NOVO
        return repository.findByGroupIdAndRecordedAtGreaterThanEqualAndRecordedAtLessThan( // NOVO
                        groupId.value(), from, to).stream() // NOVO
                .map(LedgerPersistenceMapper::toDomain) // NOVO
                .toList(); // NOVO
    } // NOVO

    @Override
    public Optional<LedgerEntry> findByIdAndGroup(LedgerEntryId id, GroupId groupId) {
        return repository.findByIdAndGroupId(id.value(), groupId.value()).map(LedgerPersistenceMapper::toDomain);
    }

    @Override
    public boolean isReversed(LedgerEntryId id) {
        return repository.existsByReversesEntryId(id.value());
    }
}
