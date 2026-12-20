package com.futgestorapi.integration;

import com.futgestorapi.identity.application.command.AcceptInvitationCommand;
import com.futgestorapi.identity.application.command.InviteUserCommand;
import com.futgestorapi.identity.application.port.in.AcceptInvitationUseCase;
import com.futgestorapi.identity.application.port.in.InviteUserUseCase;
import com.futgestorapi.identity.application.port.out.*;
import com.futgestorapi.identity.application.result.InvitationIssuedResult;
import com.futgestorapi.identity.domain.exception.InvitationAlreadyUsedException;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class IdentityPersistenceIntegrationTest {

    private static final GroupId GROUP = new GroupId(UUID.fromString("00000000-0000-0000-0000-0000000000a1"));

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private LoadUserPort loadUserPort;
    @Autowired
    private SaveUserPort saveUserPort;
    @Autowired
    private LoadMembershipPort loadMembershipPort;
    @Autowired
    private SaveMembershipPort saveMembershipPort;
    @Autowired
    private LoadInvitationPort loadInvitationPort;
    @Autowired
    private SaveInvitationPort saveInvitationPort;
    @Autowired
    private InviteUserUseCase inviteUserUseCase;
    @Autowired
    private AcceptInvitationUseCase acceptInvitationUseCase;

    @BeforeEach
    void setUp() {
        cleanUp();
        jdbc.update("""
                INSERT INTO football_group (id, slug, name, active, primary_color, secondary_color, accent_color)
                VALUES (?, 'idt-grupo', 'Grupo Identidade', true, '#1B3FA0', '#D5202A', '#B8BEC6')
                """, GROUP.value());
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM invitation WHERE group_id = ?", GROUP.value());
        jdbc.update("DELETE FROM group_membership WHERE group_id = ?", GROUP.value());
        jdbc.update("DELETE FROM app_user WHERE email LIKE '%@it.test'");
        jdbc.update("DELETE FROM football_group WHERE id = ?", GROUP.value());
    }

    private UserAccount activeUser(String email) {
        return saveUserPort.save(UserAccount.invite(UserId.newId(), new Email(email), "Pessoa").activate("hash"));
    }

    @Test
    void userSurvivesARoundTripAndActivationIsPersisted() {
        UserAccount invited = UserAccount.invite(UserId.newId(), new Email("ana@it.test"), "Ana");
        saveUserPort.save(invited);

        assertThat(loadUserPort.findByEmail(new Email("ana@it.test"))).hasValueSatisfying(user -> {
            assertThat(user.status()).isEqualTo(UserStatus.PENDING);
            assertThat(user.passwordHash()).isNull();
        });

        saveUserPort.save(invited.activate("$2a$hash"));

        assertThat(loadUserPort.findByEmail(new Email("ana@it.test"))).hasValueSatisfying(user -> {
            assertThat(user.status()).isEqualTo(UserStatus.ACTIVE);
            assertThat(user.passwordHash()).isEqualTo("$2a$hash");
        });
    }

    @Test
    void membershipIsUniquePerPersonAndGroupAndRespectsTheGroupBoundary() {
        UserAccount user = activeUser("bia@it.test");
        saveMembershipPort.save(new GroupMembership(user.id(), GROUP, GroupRole.MEMBER, true));

        assertThat(loadMembershipPort.find(user.id(), GROUP)).isPresent();
        assertThat(loadMembershipPort.existsActiveMemberWithEmail(GROUP, new Email("bia@it.test"))).isTrue();
        assertThat(loadMembershipPort.existsActiveMemberWithEmail(
                new GroupId(UUID.randomUUID()), new Email("bia@it.test"))).isFalse();

        saveMembershipPort.save(new GroupMembership(user.id(), GROUP, GroupRole.MEMBER, false));

        assertThat(loadMembershipPort.existsActiveMemberWithEmail(GROUP, new Email("bia@it.test"))).isFalse();
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM group_membership WHERE group_id = ?", Integer.class, GROUP.value()))
                .isEqualTo(1);
    }

    @Test
    void systemInvitationWithoutInviterSurvivesARoundTrip() {
        Instant now = Instant.parse("2026-12-19T12:00:00Z");
        String tokenHash = "a".repeat(64);
        Invitation invitation = Invitation.issue(InvitationId.newId(), GROUP, new Email("gestor@it.test"),
                "Primeiro Gestor", GroupRole.MANAGER, tokenHash, null, now, Duration.ofDays(7));
        saveInvitationPort.save(invitation);

        assertThat(loadInvitationPort.findByTokenHash(tokenHash)).hasValue(invitation);

        Invitation accepted = invitation.accept(now.plusSeconds(60));
        saveInvitationPort.save(accepted);

        assertThat(loadInvitationPort.findByTokenHash(tokenHash)).hasValueSatisfying(stored -> {
            assertThat(stored.status()).isEqualTo(InvitationStatus.ACCEPTED);
            assertThat(stored.acceptedAt()).isEqualTo(now.plusSeconds(60));
        });
    }

    @Test
    void databaseRejectsTwoAccountsWithTheSameEmail() {
        activeUser("dup@it.test");

        assertThatThrownBy(() -> activeUser("dup@it.test")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void completeInvitationFlowWorksAgainstTheRealDatabase() {
        UserAccount manager = activeUser("gestor@it.test");
        saveMembershipPort.save(new GroupMembership(manager.id(), GROUP, GroupRole.MANAGER, true));

        InvitationIssuedResult issued = inviteUserUseCase.execute(new InviteUserCommand(
                GROUP, manager.id(), new Email("novo@it.test"), "Novo Membro", GroupRole.MEMBER));

        String storedHash = jdbc.queryForObject(
                "SELECT token_hash FROM invitation WHERE id = ?", String.class, issued.invitationId().value());
        assertThat(storedHash).hasSize(64).isNotEqualTo(issued.token());

        acceptInvitationUseCase.execute(new AcceptInvitationCommand(issued.token(), "senha-segura-123"));

        UserAccount account = loadUserPort.findByEmail(new Email("novo@it.test")).orElseThrow();
        assertThat(account.status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(new BCryptPasswordEncoder().matches("senha-segura-123", account.passwordHash())).isTrue();
        assertThat(loadMembershipPort.find(account.id(), GROUP)).hasValueSatisfying(membership -> {
            assertThat(membership.role()).isEqualTo(GroupRole.MEMBER);
            assertThat(membership.active()).isTrue();
        });
        assertThat(loadInvitationPort.findByTokenHash(storedHash))
                .hasValueSatisfying(invitation -> assertThat(invitation.status()).isEqualTo(InvitationStatus.ACCEPTED));

        assertThatThrownBy(() -> acceptInvitationUseCase.execute(
                new AcceptInvitationCommand(issued.token(), "senha-segura-123")))
                .isInstanceOf(InvitationAlreadyUsedException.class);
    }
}
