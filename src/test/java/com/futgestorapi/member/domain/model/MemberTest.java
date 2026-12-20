package com.futgestorapi.member.domain.model;

import com.futgestorapi.member.domain.exception.InvalidMemberDataException;
import com.futgestorapi.member.domain.exception.InvalidMemberStatusTransitionException;
import com.futgestorapi.member.domain.exception.MemberAlreadyLinkedException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final LocalDate JOINED = LocalDate.of(2005, 3, 12);

    private Member newMember() {
        return Member.register(GROUP, "  João   da Silva ", new PhoneNumber("98991234567"),
                MemberPosition.OUTFIELD, JOINED, null);
    }

    @Test
    void registerCreatesActiveMemberWithoutLoginAndNormalizesName() {
        Member member = newMember();

        assertThat(member.status()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(member.fullName()).isEqualTo("João da Silva");
        assertThat(member.hasLogin()).isFalse();
        assertThat(member.groupId()).isEqualTo(GROUP);
    }

    @Test
    void blankNotesBecomeNull() {
        Member member = Member.register(GROUP, "Ana", null, MemberPosition.GOALKEEPER, JOINED, "   ");

        assertThat(member.notes()).isNull();
        assertThat(member.phone()).isNull();
    }

    @Test
    void rejectsInvalidName() {
        assertThatThrownBy(() -> Member.register(GROUP, " ", null, MemberPosition.OUTFIELD, JOINED, null))
                .isInstanceOf(InvalidMemberDataException.class);
        assertThatThrownBy(() -> Member.register(GROUP, null, null, MemberPosition.OUTFIELD, JOINED, null))
                .isInstanceOf(InvalidMemberDataException.class);
        assertThatThrownBy(() -> Member.register(GROUP, "A".repeat(121), null, MemberPosition.OUTFIELD, JOINED, null))
                .isInstanceOf(InvalidMemberDataException.class);
    }

    @Test
    void rejectsNotesLongerThanLimit() {
        assertThatThrownBy(() -> Member.register(GROUP, "Ana", null, MemberPosition.OUTFIELD, JOINED, "x".repeat(501)))
                .isInstanceOf(InvalidMemberDataException.class);
    }

    @Test
    void updateDetailsKeepsIdentityStatusAndLogin() {
        UUID user = UUID.randomUUID();
        Member member = newMember().linkToUser(user).putOnLeave();

        Member updated = member.updateDetails("João Souza", null, MemberPosition.GOALKEEPER, JOINED, "obs");

        assertThat(updated.id()).isEqualTo(member.id());
        assertThat(updated.status()).isEqualTo(MemberStatus.ON_LEAVE);
        assertThat(updated.linkedUserId()).isEqualTo(user);
        assertThat(updated.position()).isEqualTo(MemberPosition.GOALKEEPER);
    }

    @Test
    void inactiveMemberCannotBeEdited() {
        Member inactive = newMember().deactivate();

        assertThatThrownBy(() -> inactive.updateDetails("Novo", null, MemberPosition.OUTFIELD, JOINED, null))
                .isInstanceOf(InvalidMemberStatusTransitionException.class);
    }

    @Test
    void leaveCycle() {
        Member onLeave = newMember().putOnLeave();
        assertThat(onLeave.status()).isEqualTo(MemberStatus.ON_LEAVE);
        assertThat(onLeave.isActive()).isFalse();

        assertThat(onLeave.returnFromLeave().status()).isEqualTo(MemberStatus.ACTIVE);
    }

    @Test
    void invalidLeaveTransitions() {
        Member active = newMember();

        assertThatThrownBy(active::returnFromLeave).isInstanceOf(InvalidMemberStatusTransitionException.class);
        assertThatThrownBy(() -> active.putOnLeave().putOnLeave())
                .isInstanceOf(InvalidMemberStatusTransitionException.class);
        assertThatThrownBy(() -> active.deactivate().putOnLeave())
                .isInstanceOf(InvalidMemberStatusTransitionException.class);
    }

    @Test
    void deactivateAndReactivate() {
        Member inactive = newMember().putOnLeave().deactivate();
        assertThat(inactive.status()).isEqualTo(MemberStatus.INACTIVE);

        assertThat(inactive.reactivate().status()).isEqualTo(MemberStatus.ACTIVE);
        assertThatThrownBy(inactive::deactivate).isInstanceOf(InvalidMemberStatusTransitionException.class);
        assertThatThrownBy(() -> newMember().reactivate()).isInstanceOf(InvalidMemberStatusTransitionException.class);
    }

    @Test
    void linkToUserIsIdempotentButCannotBeReplaced() {
        UUID user = UUID.randomUUID();
        Member linked = newMember().linkToUser(user);

        assertThat(linked.hasLogin()).isTrue();
        assertThat(linked.linkToUser(user).linkedUserId()).isEqualTo(user);
        assertThatThrownBy(() -> linked.linkToUser(UUID.randomUUID())).isInstanceOf(MemberAlreadyLinkedException.class);
    }

    @Test
    void operationsDoNotMutateTheOriginal() {
        Member original = newMember();
        original.putOnLeave();

        assertThat(original.status()).isEqualTo(MemberStatus.ACTIVE);
    }
}
