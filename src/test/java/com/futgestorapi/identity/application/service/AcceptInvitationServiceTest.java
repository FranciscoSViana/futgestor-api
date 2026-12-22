package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.AcceptInvitationCommand;
import com.futgestorapi.identity.application.command.InviteUserCommand;
import com.futgestorapi.identity.application.result.AcceptInvitationResult;
import com.futgestorapi.identity.domain.exception.*;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.identity.support.*;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AcceptInvitationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-19T12:00:00Z");
    private static final String PASSWORD = "senha-segura-123";

    private final GroupId groupA = new GroupId(UUID.randomUUID());
    private final FakeIdentityStore store = new FakeIdentityStore();
    private final FakeTokenGenerator tokens = new FakeTokenGenerator();
    private final TestClock clock = new TestClock(NOW);
    private final FakeMemberAccountLinker linker = new FakeMemberAccountLinker(); // NOVO
    private final AcceptInvitationService service = new AcceptInvitationService(
            store, store, store, store, store, new FakePasswordHasher(), tokens, linker, clock); // NOVO

    private UserAccount manager;
    private InviteUserService invite;
    private String token;

    @BeforeEach
    void issueInvitation() {
        manager = store.addMember(groupA, GroupRole.MANAGER, true, "gestor@exemplo.com");
        invite = new InviteUserService(store, store, tokens, linker, clock, Duration.ofDays(7)); // NOVO
        token = invite.execute(new InviteUserCommand(
                groupA, manager.id(), new Email("novo@exemplo.com"), "Novo Membro", GroupRole.MEMBER)).token();
    }

    @Test
    void acceptingCreatesActiveAccountWithHashedPasswordAndMembership() {
        AcceptInvitationResult result = service.execute(new AcceptInvitationCommand(token, PASSWORD));

        assertThat(result.groupId()).isEqualTo(groupA);
        assertThat(result.role()).isEqualTo(GroupRole.MEMBER);

        UserAccount account = store.findByEmail(new Email("novo@exemplo.com")).orElseThrow();
        assertThat(account.status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(account.passwordHash()).isEqualTo("hashed:" + PASSWORD).isNotEqualTo(PASSWORD);
        assertThat(store.find(account.id(), groupA)).hasValueSatisfying(m -> assertThat(m.active()).isTrue());
        assertThat(store.invitations.values())
                .allSatisfy(i -> assertThat(i.status()).isEqualTo(InvitationStatus.ACCEPTED));
        assertThat(linker.links).isEmpty(); // NOVO: sem memberId, nada é vinculado
    }

    @Test
    void acceptingAnInvitationForAMemberRecordLinksTheAccountToIt() { // NOVO
        UUID memberId = linker.addMember(groupA);
        String linkedToken = invite.execute(new InviteUserCommand(
                groupA, manager.id(), new Email("ana@exemplo.com"), "Ana", GroupRole.MEMBER, memberId)).token();

        service.execute(new AcceptInvitationCommand(linkedToken, PASSWORD));

        UserAccount account = store.findByEmail(new Email("ana@exemplo.com")).orElseThrow();
        assertThat(linker.links).containsEntry(memberId, account.id().value());
    }

    @Test
    void ifLinkingFailsTheErrorPropagatesSoTheTransactionIsRolledBack() { // NOVO
        UUID memberId = linker.addMember(groupA);
        String linkedToken = invite.execute(new InviteUserCommand(
                groupA, manager.id(), new Email("ana@exemplo.com"), "Ana", GroupRole.MEMBER, memberId)).token();
        linker.links.put(memberId, UUID.randomUUID()); // outra conta assumiu o cadastro no meio do caminho

        assertThatThrownBy(() -> service.execute(new AcceptInvitationCommand(linkedToken, PASSWORD)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("MEMBER_ALREADY_LINKED");
    }

    @Test
    void unknownTokenIsNotFound() {
        assertThatThrownBy(() -> service.execute(new AcceptInvitationCommand("token-inexistente", PASSWORD)))
                .isInstanceOf(InvitationNotFoundException.class);
    }

    @Test
    void expiredInvitationIsRejectedAndNothingIsCreated() {
        clock.advance(Duration.ofDays(7));

        assertThatThrownBy(() -> service.execute(new AcceptInvitationCommand(token, PASSWORD)))
                .isInstanceOf(InvitationExpiredException.class);
        assertThat(store.users).hasSize(1);
        assertThat(store.memberships).hasSize(1);
    }

    @Test
    void invitationCannotBeUsedTwice() {
        service.execute(new AcceptInvitationCommand(token, PASSWORD));

        assertThatThrownBy(() -> service.execute(new AcceptInvitationCommand(token, PASSWORD)))
                .isInstanceOf(InvitationAlreadyUsedException.class);
        assertThat(store.users).hasSize(2);
    }

    @Test
    void existingEmailMustLogInInsteadAndInvitationStaysPending() {
        store.addActiveUser("novo@exemplo.com");

        assertThatThrownBy(() -> service.execute(new AcceptInvitationCommand(token, PASSWORD)))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
        assertThat(store.invitations.values())
                .allSatisfy(i -> assertThat(i.status()).isEqualTo(InvitationStatus.PENDING));
    }

    @Test
    void weakPasswordIsRejectedBeforeAnythingIsSaved() {
        assertThatThrownBy(() -> service.execute(new AcceptInvitationCommand(token, "curta")))
                .isInstanceOf(WeakPasswordException.class);
        assertThat(store.users).hasSize(1);
        assertThat(store.invitations.values())
                .allSatisfy(i -> assertThat(i.status()).isEqualTo(InvitationStatus.PENDING));
    }
}
