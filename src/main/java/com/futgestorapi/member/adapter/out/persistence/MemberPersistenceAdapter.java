package com.futgestorapi.member.adapter.out.persistence;

import com.futgestorapi.member.adapter.out.persistence.mapper.MemberPersistenceMapper;
import com.futgestorapi.member.adapter.out.persistence.repository.MemberJpaRepository;
import com.futgestorapi.member.application.port.out.ListMembersPort;
import com.futgestorapi.member.application.port.out.LoadMemberByUserPort;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class MemberPersistenceAdapter implements LoadMemberPort, ListMembersPort, SaveMemberPort, LoadMemberByUserPort {

    private final MemberJpaRepository repository;
    private final MemberPersistenceMapper mapper;

    MemberPersistenceAdapter(MemberJpaRepository repository, MemberPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<Member> findByIdAndGroup(MemberId id, GroupId groupId) {
        return repository.findByIdAndGroupId(id.value(), groupId.value()).map(mapper::toDomain);
    }

    @Override
    public List<Member> findByGroup(GroupId groupId) {
        return repository.findByGroupIdOrderByFullNameAsc(groupId.value()).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Member> findByGroupAndStatus(GroupId groupId, MemberStatus status) {
        return repository.findByGroupIdAndStatusOrderByFullNameAsc(groupId.value(), status.name()).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Member> findByGroupAndUser(GroupId groupId, UUID userId) { // NOVO
        return repository.findByGroupIdAndLinkedUserId(groupId.value(), userId).map(mapper::toDomain);
    }

    @Override
    public Member save(Member member) {
        return mapper.toDomain(repository.save(mapper.toEntity(member)));
    }
}
