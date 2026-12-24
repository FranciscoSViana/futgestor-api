package com.futgestorapi.member.domain.model;

import com.futgestorapi.member.domain.exception.InvalidMemberStatusTransitionException;
import com.futgestorapi.member.domain.exception.MemberAlreadyAnonymizedException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberAnonymizationTest {

    private final GroupId group = new GroupId(UUID.randomUUID());

    private Member linkedMember() {
        return Member.register(group, "Ana Souza", new PhoneNumber("86999998888"), MemberPosition.GOALKEEPER,
                LocalDate.of(2020, 3, 1), "Chama só depois das 18h").linkToUser(UUID.randomUUID());
    }

    @Test
    void erasesWhatIdentifiesThePersonAndKeepsWhatTheBillingNeeds() {
        Member ana = linkedMember();

        Member anonymous = ana.anonymize();

        assertThat(anonymous.fullName()).isEqualTo(Member.ANONYMIZED_NAME);
        assertThat(anonymous.phone()).isNull();
        assertThat(anonymous.notes()).isNull();
        assertThat(anonymous.linkedUserId()).isNull();
        assertThat(anonymous.status()).isEqualTo(MemberStatus.INACTIVE);
        assertThat(anonymous.isAnonymized()).isTrue();
        assertThat(anonymous.id()).isEqualTo(ana.id());
        assertThat(anonymous.groupId()).isEqualTo(group);
        assertThat(anonymous.position()).isEqualTo(MemberPosition.GOALKEEPER);
        assertThat(anonymous.joinedOn()).isEqualTo(LocalDate.of(2020, 3, 1));
    }

    @Test
    void anAnonymizedMemberCannotBeAnonymizedAgain() {
        Member anonymous = linkedMember().anonymize();

        assertThatThrownBy(anonymous::anonymize).isInstanceOf(MemberAlreadyAnonymizedException.class);
    }

    @Test
    void anAnonymizedMemberCannotBeReactivatedOrLinked() {
        Member anonymous = linkedMember().anonymize();

        assertThatThrownBy(anonymous::reactivate).isInstanceOf(InvalidMemberStatusTransitionException.class);
        assertThatThrownBy(() -> anonymous.linkToUser(UUID.randomUUID()))
                .isInstanceOf(InvalidMemberStatusTransitionException.class);
    }

    @Test
    void anOrdinaryMemberIsNotAnonymizedAndCanStillBeReactivated() {
        Member ana = Member.register(group, "Ana Souza", null, MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null);

        assertThat(ana.isAnonymized()).isFalse();
        assertThat(ana.deactivate().reactivate().isActive()).isTrue();
    }
}
