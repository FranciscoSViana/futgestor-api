package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.out.AnonymizeInvitationsPort;
import com.futgestorapi.identity.application.port.out.ListInvitationsByMemberPort;
import com.futgestorapi.identity.application.port.out.LoadUserByIdPort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberIdentitySnapshot;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MemberIdentityDataServiceTest {

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID memberId = UUID.randomUUID();
    private final LoadUserByIdPort loadUser = mock(LoadUserByIdPort.class);
    private final ListInvitationsByMemberPort listInvitations = mock(ListInvitationsByMemberPort.class);
    private final AnonymizeInvitationsPort anonymizeInvitations = mock(AnonymizeInvitationsPort.class);
    private final MemberIdentityDataService service =
            new MemberIdentityDataService(loadUser, listInvitations, anonymizeInvitations);

    @Test
    void snapshotHasTheAccountEmailAndTheInvitations() {
        UUID userId = UUID.randomUUID();
        when(loadUser.findById(new UserId(userId))).thenReturn(Optional.of(
                UserAccount.invite(new UserId(userId), new Email("Ana@Web.test"), "Ana Souza")));
        MemberIdentitySnapshot.InvitationData invitation = new MemberIdentitySnapshot.InvitationData(
                "ana@web.test", "PENDING", Instant.parse("2026-01-01T00:00:00Z"), null);
        when(listInvitations.findByMember(group, memberId)).thenReturn(List.of(invitation));

        MemberIdentitySnapshot snapshot = service.snapshotOf(group, memberId, userId);

        assertThat(snapshot.accountEmail()).isEqualTo("ana@web.test");
        assertThat(snapshot.invitations()).containsExactly(invitation);
    }

    @Test
    void withoutALinkedAccountThereIsNoEmailAndNoUserLookup() {
        when(listInvitations.findByMember(group, memberId)).thenReturn(List.of());

        MemberIdentitySnapshot snapshot = service.snapshotOf(group, memberId, null);

        assertThat(snapshot.accountEmail()).isNull();
        assertThat(snapshot.invitations()).isEmpty();
        verifyNoInteractions(loadUser);
    }

    @Test
    void anonymizingDelegatesToThePort() {
        service.anonymizeInvitations(group, memberId);

        verify(anonymizeInvitations).anonymizeByMember(group, memberId);
    }
}
