package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.AnonymizeMemberCommand;
import com.futgestorapi.member.application.port.out.DeleteCollectionConsentPort;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.application.port.out.SavePrivacyAuditPort;
import com.futgestorapi.member.application.result.AnonymizeMemberResult;
import com.futgestorapi.member.domain.exception.AnonymizeConfirmationMismatchException;
import com.futgestorapi.member.domain.exception.MemberAlreadyAnonymizedException;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.member.domain.model.PhoneNumber;
import com.futgestorapi.member.domain.model.PrivacyAuditAction;
import com.futgestorapi.member.domain.model.PrivacyAuditEntry;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberIdentityData;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AnonymizeMemberServiceTest {

    private static final String MANAGER = "gestor@web.test";
    private static final Instant NOW = Instant.parse("2026-12-24T10:00:00Z");

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LoadMemberPort loadMember = mock(LoadMemberPort.class);
    private final SaveMemberPort saveMember = mock(SaveMemberPort.class);
    private final DeleteCollectionConsentPort deleteConsent = mock(DeleteCollectionConsentPort.class);
    private final MemberIdentityData identity = mock(MemberIdentityData.class);
    private final SavePrivacyAuditPort saveAudit = mock(SavePrivacyAuditPort.class);
    private final AnonymizeMemberService service = new AnonymizeMemberService(
            managerAccess, loadMember, saveMember, deleteConsent, identity, saveAudit,
            Clock.fixed(NOW, ZoneOffset.UTC));

    private Member ana() {
        Member member = Member.register(group, "Ana Souza", new PhoneNumber("86999998888"), MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), "obs");
        when(loadMember.findByIdAndGroup(member.id(), group)).thenReturn(Optional.of(member));
        return member;
    }

    @Test
    void anonymizesEverywhereAndRecordsTheAction() {
        Member ana = ana();

        AnonymizeMemberResult result = service.execute(new AnonymizeMemberCommand(group, ana.id(), "  ana   SOUZA ", MANAGER));

        assertThat(result.memberId()).isEqualTo(ana.id().value());
        assertThat(result.anonymizedAt()).isEqualTo(NOW);
        verify(identity).anonymizeInvitations(group, ana.id().value());
        verify(deleteConsent).deleteByMember(ana.id());
        ArgumentCaptor<Member> saved = ArgumentCaptor.forClass(Member.class);
        verify(saveMember).save(saved.capture());
        assertThat(saved.getValue().isAnonymized()).isTrue();
        assertThat(saved.getValue().status()).isEqualTo(MemberStatus.INACTIVE);
        assertThat(saved.getValue().phone()).isNull();
        ArgumentCaptor<PrivacyAuditEntry> audit = ArgumentCaptor.forClass(PrivacyAuditEntry.class);
        verify(saveAudit).save(audit.capture());
        assertThat(audit.getValue().action()).isEqualTo(PrivacyAuditAction.ANONYMIZE);
        assertThat(audit.getValue().performedBy()).isEqualTo(MANAGER);
        assertThat(audit.getValue().performedAt()).isEqualTo(NOW);
        assertThat(audit.getValue().memberId()).isEqualTo(ana.id());
        verify(managerAccess).requireManager(MANAGER, group);
    }

    @Test
    void aWrongConfirmationChangesNothing() {
        Member ana = ana();

        assertThatThrownBy(() -> service.execute(new AnonymizeMemberCommand(group, ana.id(), "Outra Pessoa", MANAGER)))
                .isInstanceOf(AnonymizeConfirmationMismatchException.class);
        assertThatThrownBy(() -> service.execute(new AnonymizeMemberCommand(group, ana.id(), null, MANAGER)))
                .isInstanceOf(AnonymizeConfirmationMismatchException.class);
        verifyNoInteractions(identity, deleteConsent, saveMember, saveAudit);
    }

    @Test
    void anAlreadyAnonymizedMemberIsRefused() {
        Member anonymous = ana().anonymize();
        when(loadMember.findByIdAndGroup(anonymous.id(), group)).thenReturn(Optional.of(anonymous));

        assertThatThrownBy(() -> service.execute(
                new AnonymizeMemberCommand(group, anonymous.id(), Member.ANONYMIZED_NAME, MANAGER)))
                .isInstanceOf(MemberAlreadyAnonymizedException.class);
        verifyNoInteractions(identity, deleteConsent, saveMember, saveAudit);
    }

    @Test
    void aMemberOfAnotherGroupIsNotFound() {
        Member stranger = Member.register(new GroupId(UUID.randomUUID()), "Outro Grupo", null,
                MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null);
        when(loadMember.findByIdAndGroup(stranger.id(), group)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(
                new AnonymizeMemberCommand(group, stranger.id(), "Outro Grupo", MANAGER)))
                .isInstanceOf(MemberNotFoundException.class);
        verifyNoInteractions(identity, deleteConsent, saveMember, saveAudit);
    }

    @Test
    void aNonManagerChangesNothing() {
        doThrow(new SecurityException("não é gestor")).when(managerAccess).requireManager(MANAGER, group);

        assertThatThrownBy(() -> service.execute(
                new AnonymizeMemberCommand(group, new Member(
                        com.futgestorapi.member.domain.model.MemberId.newId(), group, "Ana Souza", null,
                        MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null, MemberStatus.ACTIVE, null).id(),
                        "Ana Souza", MANAGER)))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(loadMember, identity, deleteConsent, saveMember, saveAudit);
        verify(saveAudit, org.mockito.Mockito.never()).save(any());
    }
}
