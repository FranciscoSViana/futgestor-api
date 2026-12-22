package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.InviteUserCommand;
import com.futgestorapi.identity.application.result.InvitationIssuedResult;
import com.futgestorapi.identity.domain.exception.MemberAlreadyInGroupException;
import com.futgestorapi.identity.domain.exception.NotGroupManagerException;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.identity.support.FakeIdentityStore;
import com.futgestorapi.identity.support.FakeMemberAccountLinker;
import com.futgestorapi.identity.support.FakeTokenGenerator;
import com.futgestorapi.identity.support.TestClock;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InviteUserServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-19T12:00:00Z");

    private final GroupId groupA = new GroupId(UUID.randomUUID());
    private final GroupId groupB = new GroupId(UUID.randomUUID());
    private final FakeIdentityStore store = new FakeIdentityStore();
    private final FakeTokenGenerator tokens = new FakeTokenGenerator();
    private final FakeMemberAccountLinker linker = new FakeMemberAccountLinker(); // NOVO
    private final InviteUserService service =
            new InviteUserService(store, store, tokens, linker, new TestClock(NOW), Duration.ofDays(7)); // NOVO

    private InviteUserCommand invite(GroupId group, UserAccount inviter, String email) {
        return new InviteUserCommand(group, inviter.id(), new Email(email), "Novo Membro", GroupRole.MEMBER);
    }

    @Test
    void managerIssuesInvitationAndOnlyTheTokenHashIsStored() {
        UserAccount manager = store.addMember(groupA, GroupRole.MANAGER, true, "gestor@exemplo.com");

        InvitationIssuedResult result = service.execute(invite(groupA, manager, "novo@exemplo.com"));

        assertThat(result.token()).isNotBlank();
        assertThat(result.expiresAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
        Invitation stored = store.invitations.get(result.invitationId());
        assertThat(stored.status()).isEqualTo(InvitationStatus.PENDING);
        assertThat(stored.groupId()).isEqualTo(groupA);
        assertThat(stored.tokenHash()).isEqualTo(tokens.hash(result.token())).isNotEqualTo(result.token());
        assertThat(stored.memberId()).isNull();
        assertThat(linker.requireCalls).isZero();
    }

    @Test
    void plainMemberCannotInvite() {
        UserAccount member = store.addMember(groupA, GroupRole.MEMBER, true, "membro@exemplo.com");

        assertThatThrownBy(() -> service.execute(invite(groupA, member, "novo@exemplo.com")))
                .isInstanceOf(NotGroupManagerException.class);
        assertThat(store.invitations).isEmpty();
    }

    @Test
    void managerOfAnotherGroupCannotInviteIntoThisGroup() {
        UserAccount managerOfB = store.addMember(groupB, GroupRole.MANAGER, true, "gestor-b@exemplo.com");

        assertThatThrownBy(() -> service.execute(invite(groupA, managerOfB, "novo@exemplo.com")))
                .isInstanceOf(NotGroupManagerException.class);
        assertThat(store.invitations).isEmpty();
    }

    @Test
    void inactiveManagerCannotInvite() {
        UserAccount inactive = store.addMember(groupA, GroupRole.MANAGER, false, "ex-gestor@exemplo.com");

        assertThatThrownBy(() -> service.execute(invite(groupA, inactive, "novo@exemplo.com")))
                .isInstanceOf(NotGroupManagerException.class);
    }

    @Test
    void cannotInviteSomeoneWhoIsAlreadyAnActiveMemberOfTheGroup() {
        UserAccount manager = store.addMember(groupA, GroupRole.MANAGER, true, "gestor@exemplo.com");
        store.addMember(groupA, GroupRole.MEMBER, true, "ja-membro@exemplo.com");

        assertThatThrownBy(() -> service.execute(invite(groupA, manager, "ja-membro@exemplo.com")))
                .isInstanceOf(MemberAlreadyInGroupException.class);
    }

    @Test
    void personFromAnotherGroupCanStillBeInvited() {
        UserAccount managerOfB = store.addMember(groupB, GroupRole.MANAGER, true, "gestor-b@exemplo.com");
        store.addMember(groupA, GroupRole.MEMBER, true, "pessoa@exemplo.com");

        InvitationIssuedResult result = service.execute(invite(groupB, managerOfB, "pessoa@exemplo.com"));

        assertThat(store.invitations.get(result.invitationId()).groupId()).isEqualTo(groupB);
    }

    // ---- convite ligado ao cadastro de um membro (9.1) ----------------------------------------

    @Test
    void invitationCanCarryTheMemberRecordTheAccountWillTakeOver() { // NOVO
        UserAccount manager = store.addMember(groupA, GroupRole.MANAGER, true, "gestor@exemplo.com");
        UUID memberId = linker.addMember(groupA);

        InvitationIssuedResult result = service.execute(new InviteUserCommand(
                groupA, manager.id(), new Email("novo@exemplo.com"), "Novo Membro", GroupRole.MEMBER, memberId));

        assertThat(store.invitations.get(result.invitationId()).memberId()).isEqualTo(memberId);
        assertThat(linker.requireCalls).isEqualTo(1);
    }

    @Test
    void unknownMemberRecordStopsTheInvitation() { // NOVO
        UserAccount manager = store.addMember(groupA, GroupRole.MANAGER, true, "gestor@exemplo.com");

        assertThatThrownBy(() -> service.execute(new InviteUserCommand(
                groupA, manager.id(), new Email("novo@exemplo.com"), "Novo", GroupRole.MEMBER, UUID.randomUUID())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("MEMBER_NOT_FOUND");
        assertThat(store.invitations).isEmpty();
    }

    @Test
    void memberRecordOfAnotherGroupIsNotLinkable() { // NOVO
        UserAccount manager = store.addMember(groupA, GroupRole.MANAGER, true, "gestor@exemplo.com");
        UUID memberOfB = linker.addMember(groupB);

        assertThatThrownBy(() -> service.execute(new InviteUserCommand(
                groupA, manager.id(), new Email("novo@exemplo.com"), "Novo", GroupRole.MEMBER, memberOfB)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(store.invitations).isEmpty();
    }

    @Test
    void permissionIsCheckedBeforeTheMemberRecordIsTouched() { // NOVO
        UserAccount plain = store.addMember(groupA, GroupRole.MEMBER, true, "membro@exemplo.com");
        UUID memberId = linker.addMember(groupA);

        assertThatThrownBy(() -> service.execute(new InviteUserCommand(
                groupA, plain.id(), new Email("novo@exemplo.com"), "Novo", GroupRole.MEMBER, memberId)))
                .isInstanceOf(NotGroupManagerException.class);
        assertThat(linker.requireCalls).isZero();
    }
}
