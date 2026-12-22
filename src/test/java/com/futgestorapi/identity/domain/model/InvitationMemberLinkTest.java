package com.futgestorapi.identity.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class InvitationMemberLinkTest {

    private static final Instant NOW = Instant.parse("2026-12-22T12:00:00Z");

    private final GroupId group = new GroupId(UUID.randomUUID());

    private Invitation issue(UUID memberId) {
        return Invitation.issue(InvitationId.newId(), group, new Email("ana@exemplo.com"), "Ana",
                GroupRole.MEMBER, "hash", UserId.newId(), NOW, Duration.ofDays(7), memberId);
    }

    @Test
    void invitationKeepsTheMemberRecordItWasIssuedFor() {
        UUID memberId = UUID.randomUUID();

        Invitation invitation = issue(memberId);

        assertThat(invitation.memberId()).isEqualTo(memberId);
        assertThat(invitation.accept(NOW.plusSeconds(60)).memberId()).isEqualTo(memberId);
        assertThat(invitation.revoke().memberId()).isEqualTo(memberId);
    }

    @Test
    void invitationWithoutMemberRecordStaysAsBefore() {
        Invitation invitation = Invitation.issue(InvitationId.newId(), group, new Email("ana@exemplo.com"), "Ana",
                GroupRole.MEMBER, "hash", UserId.newId(), NOW, Duration.ofDays(7));

        assertThat(invitation.memberId()).isNull();
        assertThat(invitation.accept(NOW.plusSeconds(60)).memberId()).isNull();
    }

    @Test
    void theElevenArgumentConstructorStillWorksForSystemInvitations() {
        Invitation invitation = new Invitation(InvitationId.newId(), group, new Email("gestor@exemplo.com"),
                "Gestor", GroupRole.MANAGER, "hash", null, NOW, NOW.plus(Duration.ofDays(30)),
                InvitationStatus.PENDING, null);

        assertThat(invitation.memberId()).isNull();
    }
}
