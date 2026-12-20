package com.futgestorapi.identity.domain.model;

import com.futgestorapi.identity.domain.exception.InvitationAlreadyUsedException;
import com.futgestorapi.identity.domain.exception.InvitationExpiredException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvitationTest {

    private static final Instant NOW = Instant.parse("2026-12-19T12:00:00Z");
    private final GroupId group = new GroupId(UUID.randomUUID());

    private Invitation pending() {
        return Invitation.issue(InvitationId.newId(), group, new Email("ana@exemplo.com"), " Ana Souza ",
                GroupRole.MEMBER, "hash123", UserId.newId(), NOW, Duration.ofDays(7));
    }

    @Test
    void issuedInvitationIsPendingWithExpiryAndCleanName() {
        Invitation invitation = pending();

        assertThat(invitation.status()).isEqualTo(InvitationStatus.PENDING);
        assertThat(invitation.expiresAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
        assertThat(invitation.fullName()).isEqualTo("Ana Souza");
        assertThat(invitation.acceptedAt()).isNull();
    }

    @Test
    void acceptingBeforeExpiryMarksAcceptedWithTimestamp() {
        Instant moment = NOW.plus(Duration.ofDays(3));

        Invitation accepted = pending().accept(moment);

        assertThat(accepted.status()).isEqualTo(InvitationStatus.ACCEPTED);
        assertThat(accepted.acceptedAt()).isEqualTo(moment);
    }

    @Test
    void invitationExpiresExactlyAtTheLimit() {
        Invitation invitation = pending();

        assertThat(invitation.isExpiredAt(invitation.expiresAt().minusSeconds(1))).isFalse();
        assertThatThrownBy(() -> invitation.accept(invitation.expiresAt()))
                .isInstanceOf(InvitationExpiredException.class);
    }

    @Test
    void cannotBeAcceptedTwice() {
        Invitation accepted = pending().accept(NOW.plusSeconds(60));

        assertThatThrownBy(() -> accepted.accept(NOW.plusSeconds(120)))
                .isInstanceOf(InvitationAlreadyUsedException.class);
    }

    @Test
    void revokedInvitationCannotBeAccepted() {
        Invitation revoked = pending().revoke();

        assertThat(revoked.status()).isEqualTo(InvitationStatus.REVOKED);
        assertThatThrownBy(() -> revoked.accept(NOW.plusSeconds(60)))
                .isInstanceOf(InvitationAlreadyUsedException.class);
    }

    @Test
    void rejectsNonPositiveValidity() {
        assertThatThrownBy(() -> Invitation.issue(InvitationId.newId(), group, new Email("a@b.com"), "Ana",
                GroupRole.MEMBER, "h", null, NOW, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Invitation.issue(InvitationId.newId(), group, new Email("a@b.com"), "Ana",
                GroupRole.MEMBER, "h", null, NOW, Duration.ofDays(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void allowsSystemInvitationWithoutInviter() {
        Invitation system = Invitation.issue(InvitationId.newId(), group, new Email("gestor@exemplo.com"),
                "Primeiro Gestor", GroupRole.MANAGER, "h", null, NOW, Duration.ofDays(7));

        assertThat(system.invitedBy()).isNull();
    }

    @Test
    void toStringNeverExposesTheTokenHash() {
        assertThat(pending().toString()).doesNotContain("hash123");
    }
}
