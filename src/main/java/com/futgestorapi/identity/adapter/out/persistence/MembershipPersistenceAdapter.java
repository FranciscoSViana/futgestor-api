package com.futgestorapi.identity.adapter.out.persistence;

import com.futgestorapi.identity.adapter.out.persistence.entity.GroupMembershipJpaEntity;
import com.futgestorapi.identity.adapter.out.persistence.mapper.IdentityPersistenceMapper;
import com.futgestorapi.identity.adapter.out.persistence.repository.GroupMembershipJpaRepository;
import com.futgestorapi.identity.application.port.out.GroupManagersPort; // NOVO
import com.futgestorapi.identity.application.port.out.LoadGroupMembershipsPort; // NOVO
import com.futgestorapi.identity.application.port.out.LoadMembershipPort;
import com.futgestorapi.identity.application.port.out.LoadUserMembershipsPort;
import com.futgestorapi.identity.application.port.out.SaveMembershipPort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.GroupRole; // NOVO
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class MembershipPersistenceAdapter implements LoadMembershipPort, SaveMembershipPort, LoadUserMembershipsPort,
        GroupManagersPort, LoadGroupMembershipsPort { // NOVO

    private final GroupMembershipJpaRepository repository;

    MembershipPersistenceAdapter(GroupMembershipJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<GroupMembership> find(UserId userId, GroupId groupId) {
        return repository.findByUserIdAndGroupId(userId.value(), groupId.value())
                .map(IdentityPersistenceMapper::toMembership);
    }

    @Override
    public boolean existsActiveMemberWithEmail(GroupId groupId, Email email) {
        return repository.existsActiveMemberWithEmail(groupId.value(), email.value());
    }

    @Override
    public List<GroupMembership> findActiveByUser(UserId userId) {
        return repository.findByUserIdAndActiveTrue(userId.value()).stream()
                .map(IdentityPersistenceMapper::toMembership)
                .toList();
    }

    // NOVO
    @Override
    public List<GroupMembership> findActiveByGroup(GroupId groupId) {
        return repository.findByGroupIdAndActiveTrue(groupId.value()).stream()
                .map(IdentityPersistenceMapper::toMembership)
                .toList();
    }

    // NOVO
    @Override
    public int lockAndCountActiveManagers(GroupId groupId) {
        return repository.lockActiveByGroupAndRole(groupId.value(), GroupRole.MANAGER).size();
    }

    /**
     * Um vínculo por pessoa e grupo: se já existe, atualiza papel e situação em vez de duplicar.
     */
    @Override
    public GroupMembership save(GroupMembership membership) {
        GroupMembershipJpaEntity entity = repository
                .findByUserIdAndGroupId(membership.userId().value(), membership.groupId().value())
                .map(existing -> {
                    existing.update(membership.role(), membership.active());
                    return existing;
                })
                .orElseGet(() -> IdentityPersistenceMapper.toMembershipEntity(UUID.randomUUID(), membership));
        return IdentityPersistenceMapper.toMembership(repository.save(entity));
    }
}
