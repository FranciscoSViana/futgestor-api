package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.ConfirmPasswordResetCommand;
import com.futgestorapi.identity.application.port.out.LoginThrottlePort;
import com.futgestorapi.identity.domain.exception.PasswordResetLinkInvalidException;
import com.futgestorapi.identity.domain.exception.WeakPasswordException;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.RecoveryChannel;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.support.*;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ConfirmPasswordResetServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");
    private static final String NEW_PASSWORD = "outra-senha-456";

    private final FakeIdentityStore identity = new FakeIdentityStore();
    private final FakeRecoveryStore recovery = new FakeRecoveryStore(identity);
    private final FakeTokenGenerator tokens = new FakeTokenGenerator();
    private final TestClock clock = new TestClock(NOW);
    private final List<Email> terminated = new ArrayList<>();
    private final LoginThrottlePort throttle = mock(LoginThrottlePort.class);
    private final RecoveryLinkService links = new RecoveryLinkService(
            recovery, tokens, List.of(), clock, Duration.ofMinutes(30), "https://app.exemplo.com");
    private final ConfirmPasswordResetService service = new ConfirmPasswordResetService(
            recovery, recovery, recovery, identity, new FakePasswordHasher(), tokens, terminated::add, throttle, clock);

    private UserAccount ana;
    private String token;

    @BeforeEach
    void issueLink() {
        ana = identity.addMember(new GroupId(UUID.randomUUID()), GroupRole.MEMBER, true, "ana@exemplo.com");
        token = links.issue(ana, RecoveryChannel.MANUAL, null).token();
    }

    @Test
    void setsTheNewPasswordEndsSessionsAndClearsTheLoginLock() {
        service.execute(new ConfirmPasswordResetCommand(token, NEW_PASSWORD));

        UserAccount updated = identity.findByEmail(new Email("ana@exemplo.com")).orElseThrow();
        assertThat(updated.passwordHash()).isEqualTo("hashed:" + NEW_PASSWORD);
        assertThat(updated.status()).isEqualTo(ana.status());
        assertThat(terminated).containsExactly(new Email("ana@exemplo.com"));
        verify(throttle).reset(new Email("ana@exemplo.com"));
    }

    @Test
    void aLinkWorksOnlyOnce() {
        service.execute(new ConfirmPasswordResetCommand(token, NEW_PASSWORD));

        assertThatThrownBy(() -> service.execute(new ConfirmPasswordResetCommand(token, "mais-uma-senha-789")))
                .isInstanceOf(PasswordResetLinkInvalidException.class);
        assertThat(identity.users.get(ana.id()).passwordHash()).isEqualTo("hashed:" + NEW_PASSWORD);
    }

    @Test
    void anExpiredLinkIsRefused() {
        clock.advance(Duration.ofMinutes(31));

        assertThatThrownBy(() -> service.execute(new ConfirmPasswordResetCommand(token, NEW_PASSWORD)))
                .isInstanceOf(PasswordResetLinkInvalidException.class);
        assertThat(identity.users.get(ana.id()).passwordHash()).isEqualTo("hash");
    }

    @Test
    void anUnknownTokenIsRefused() {
        assertThatThrownBy(() -> service.execute(new ConfirmPasswordResetCommand("token-inexistente", NEW_PASSWORD)))
                .isInstanceOf(PasswordResetLinkInvalidException.class);
    }

    @Test
    void aWeakPasswordIsRefusedAndTheLinkSurvives() {
        assertThatThrownBy(() -> service.execute(new ConfirmPasswordResetCommand(token, "curta")))
                .isInstanceOf(WeakPasswordException.class);

        service.execute(new ConfirmPasswordResetCommand(token, NEW_PASSWORD));
        assertThat(identity.users.get(ana.id()).passwordHash()).isEqualTo("hashed:" + NEW_PASSWORD);
    }

    @Test
    void aNewerLinkInvalidatesTheOlderOne() {
        String newer = links.issue(ana, RecoveryChannel.MANUAL, null).token();

        assertThatThrownBy(() -> service.execute(new ConfirmPasswordResetCommand(token, NEW_PASSWORD)))
                .isInstanceOf(PasswordResetLinkInvalidException.class);
        service.execute(new ConfirmPasswordResetCommand(newer, NEW_PASSWORD));
    }

    @Test
    void aDisabledAccountCannotUseTheLink() {
        identity.save(ana.disable());

        assertThatThrownBy(() -> service.execute(new ConfirmPasswordResetCommand(token, NEW_PASSWORD)))
                .isInstanceOf(PasswordResetLinkInvalidException.class);
    }
}
