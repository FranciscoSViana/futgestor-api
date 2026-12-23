package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.RequestPasswordResetCommand;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.PasswordResetToken;
import com.futgestorapi.identity.domain.model.RecoveryChannel;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.support.*;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class RequestPasswordResetServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");

    private final FakeIdentityStore identity = new FakeIdentityStore();
    private final FakeRecoveryStore recovery = new FakeRecoveryStore(identity);
    private final FakeRecoveryDelivery email = new FakeRecoveryDelivery(RecoveryChannel.EMAIL);
    private final TestClock clock = new TestClock(NOW);
    private final AtomicBoolean allowed = new AtomicBoolean(true);

    private RequestPasswordResetService serviceWith(List<com.futgestorapi.identity.application.port.out.RecoveryDeliveryPort> channels) {
        RecoveryLinkService links = new RecoveryLinkService(
                recovery, new FakeTokenGenerator(), channels, clock, Duration.ofMinutes(30), "https://app.exemplo.com/");
        return new RequestPasswordResetService(identity, links, address -> allowed.get());
    }

    private RequestPasswordResetCommand ask(String address) {
        return new RequestPasswordResetCommand(new Email(address), RecoveryChannel.EMAIL);
    }

    private UserAccount ana() {
        return identity.addMember(new GroupId(UUID.randomUUID()), GroupRole.MEMBER, true, "ana@exemplo.com");
    }

    @Test
    void sendsALinkWithTheTokenAndStoresOnlyItsHash() {
        UserAccount ana = ana();

        serviceWith(List.of(email)).execute(ask("ana@exemplo.com"));

        assertThat(email.emails).containsExactly("ana@exemplo.com");
        assertThat(email.links).containsExactly("https://app.exemplo.com/redefinir-senha?token=token-1");
        PasswordResetToken stored = recovery.tokens.values().iterator().next();
        assertThat(stored.userId()).isEqualTo(ana.id());
        assertThat(stored.tokenHash()).isEqualTo("hash(token-1)").doesNotContain("redefinir");
        assertThat(stored.requestedBy()).isNull();
        assertThat(stored.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
    }

    @Test
    void unknownEmailDoesNothingAndDoesNotFail() {
        assertThatCode(() -> serviceWith(List.of(email)).execute(ask("ninguem@exemplo.com"))).doesNotThrowAnyException();

        assertThat(email.links).isEmpty();
        assertThat(recovery.tokens).isEmpty();
    }

    @Test
    void doesNothingWhenThePerEmailLimitIsReached() {
        ana();
        allowed.set(false);

        serviceWith(List.of(email)).execute(ask("ana@exemplo.com"));

        assertThat(email.links).isEmpty();
        assertThat(recovery.tokens).isEmpty();
    }

    @Test
    void doesNothingWhenNoEmailChannelIsConfigured() {
        ana();

        assertThatCode(() -> serviceWith(List.of()).execute(ask("ana@exemplo.com"))).doesNotThrowAnyException();

        assertThat(recovery.tokens).isEmpty();
    }

    @Test
    void aFailingChannelDoesNotLeakAnError() {
        ana();
        email.failing = true;

        assertThatCode(() -> serviceWith(List.of(email)).execute(ask("ana@exemplo.com"))).doesNotThrowAnyException();
    }

    @Test
    void aNewRequestReplacesThePreviousLink() {
        ana();
        RequestPasswordResetService service = serviceWith(List.of(email));

        service.execute(ask("ana@exemplo.com"));
        service.execute(ask("ana@exemplo.com"));

        List<PasswordResetToken> all = List.copyOf(recovery.tokens.values());
        assertThat(all).hasSize(2);
        assertThat(all.stream().filter(t -> t.usedAt() == null)).hasSize(1);
    }

    @Test
    void aDisabledAccountReceivesNothing() {
        UserAccount ana = ana();
        identity.save(ana.disable());

        serviceWith(List.of(email)).execute(ask("ana@exemplo.com"));

        assertThat(email.links).isEmpty();
    }
}
