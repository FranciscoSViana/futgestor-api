package com.futgestorapi.member.adapter.out.persistence.mapper;

import com.futgestorapi.member.adapter.out.persistence.entity.MemberJpaEntity;
import com.futgestorapi.member.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

@Component
public class MemberPersistenceMapper {

    public MemberJpaEntity toEntity(Member member) {
        return new MemberJpaEntity(
                member.id().value(),
                member.groupId().value(),
                member.fullName(),
                member.phone() == null ? null : member.phone().digits(),
                member.position().name(),
                member.joinedOn(),
                member.notes(),
                member.status().name(),
                member.linkedUserId());
    }

    public Member toDomain(MemberJpaEntity entity) {
        return new Member(
                new MemberId(entity.getId()),
                new GroupId(entity.getGroupId()),
                entity.getFullName(),
                PhoneNumber.optional(entity.getPhone()),
                MemberPosition.valueOf(entity.getPlayingPosition()),
                entity.getJoinedOn(),
                entity.getNotes(),
                MemberStatus.valueOf(entity.getStatus()),
                entity.getLinkedUserId());
    }
}
