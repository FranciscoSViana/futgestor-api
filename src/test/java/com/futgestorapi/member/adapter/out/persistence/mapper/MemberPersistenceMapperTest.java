package com.futgestorapi.member.adapter.out.persistence.mapper;

import com.futgestorapi.member.adapter.out.persistence.entity.MemberJpaEntity;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.PhoneNumber;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MemberPersistenceMapperTest {

    private final MemberPersistenceMapper mapper = new MemberPersistenceMapper();
    private final GroupId group = new GroupId(UUID.randomUUID());

    @Test
    void completeMemberSurvivesTheRoundTrip() {
        Member original = Member.register(group, "João da Silva", new PhoneNumber("98991234567"),
                        MemberPosition.GOALKEEPER, LocalDate.of(2005, 3, 12), "Capitão")
                .linkToUser(UUID.randomUUID())
                .putOnLeave();

        assertThat(mapper.toDomain(mapper.toEntity(original))).isEqualTo(original);
    }

    @Test
    void memberWithoutPhoneNotesOrLoginSurvivesTheRoundTrip() {
        Member original = Member.register(group, "Ana", null, MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 5), null);

        assertThat(mapper.toDomain(mapper.toEntity(original))).isEqualTo(original);
    }

    @Test
    void entityStoresPlainValuesForTheDatabase() {
        Member member = Member.register(group, "Ana", new PhoneNumber("(98) 99123-4567"),
                MemberPosition.GOALKEEPER, LocalDate.of(2020, 1, 5), null);

        MemberJpaEntity entity = mapper.toEntity(member);

        assertThat(entity.getPhone()).isEqualTo("98991234567");
        assertThat(entity.getPlayingPosition()).isEqualTo("GOALKEEPER");
        assertThat(entity.getStatus()).isEqualTo("ACTIVE");
        assertThat(entity.getGroupId()).isEqualTo(group.value());
    }
}
