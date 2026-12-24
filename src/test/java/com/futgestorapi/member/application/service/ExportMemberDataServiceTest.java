package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.ExportMemberDataCommand;
import com.futgestorapi.member.application.port.out.LoadCollectionConsentPort;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SavePrivacyAuditPort;
import com.futgestorapi.member.application.result.MemberPersonalDataResult;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.CollectionConsent;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.PhoneNumber;
import com.futgestorapi.member.domain.model.PrivacyAuditAction;
import com.futgestorapi.member.domain.model.PrivacyAuditEntry;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberIdentitySnapshot;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberIdentityData;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ExportMemberDataServiceTest {

    private static final String MANAGER = "gestor@web.test";
    private static final Instant NOW = Instant.parse("2026-12-24T10:00:00Z");

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LoadMemberPort loadMember = mock(LoadMemberPort.class);
    private final LoadCollectionConsentPort loadConsent = mock(LoadCollectionConsentPort.class);
    private final MemberIdentityData identity = mock(MemberIdentityData.class);
    private final SavePrivacyAuditPort saveAudit = mock(SavePrivacyAuditPort.class);
    private final ExportMemberDataService service = new ExportMemberDataService(
            managerAccess, loadMember, loadConsent, identity, saveAudit, Clock.fixed(NOW, ZoneOffset.UTC));

    private Member ana(UUID userId) {
        Member member = Member.register(group, "Ana Souza", new PhoneNumber("86999998888"), MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), "obs");
        if (userId != null) {
            member = member.linkToUser(userId);
        }
        when(loadMember.findByIdAndGroup(member.id(), group)).thenReturn(Optional.of(member));
        return member;
    }

    @Test
    void gathersTheMemberTheConsentAndTheIdentityDataAndRecordsTheExport() {
        UUID userId = UUID.randomUUID();
        Member ana = ana(userId);
        when(loadConsent.findByMember(ana.id())).thenReturn(Optional.of(
                new CollectionConsent(ana.id(), group, true, Instant.parse("2026-12-01T09:00:00Z"))));
        when(identity.snapshotOf(group, ana.id().value(), userId)).thenReturn(new MemberIdentitySnapshot(
                "ana@web.test", List.of(new MemberIdentitySnapshot.InvitationData(
                        "ana@web.test", "ACCEPTED", Instant.parse("2026-01-01T00:00:00Z"),
                        Instant.parse("2026-01-02T00:00:00Z")))));

        MemberPersonalDataResult result = service.execute(new ExportMemberDataCommand(group, ana.id(), MANAGER));

        assertThat(result.fullName()).isEqualTo("Ana Souza");
        assertThat(result.phone()).isEqualTo("86999998888");
        assertThat(result.notes()).isEqualTo("obs");
        assertThat(result.whatsappCollectionConsent()).isTrue();
        assertThat(result.consentUpdatedAt()).isEqualTo(Instant.parse("2026-12-01T09:00:00Z"));
        assertThat(result.accountEmail()).isEqualTo("ana@web.test");
        assertThat(result.invitations()).hasSize(1);
        assertThat(result.invitations().get(0).status()).isEqualTo("ACCEPTED");
        assertThat(result.exportedAt()).isEqualTo(NOW);
        assertThat(result.anonymized()).isFalse();

        ArgumentCaptor<PrivacyAuditEntry> audit = ArgumentCaptor.forClass(PrivacyAuditEntry.class);
        verify(saveAudit).save(audit.capture());
        assertThat(audit.getValue().action()).isEqualTo(PrivacyAuditAction.EXPORT);
        assertThat(audit.getValue().performedBy()).isEqualTo(MANAGER);
        verify(managerAccess).requireManager(MANAGER, group);
    }

    @Test
    void withoutConsentRecordOrAccountTheFlagsAreEmpty() {
        Member ana = ana(null);
        when(loadConsent.findByMember(ana.id())).thenReturn(Optional.empty());
        when(identity.snapshotOf(group, ana.id().value(), null)).thenReturn(new MemberIdentitySnapshot(null, List.of()));

        MemberPersonalDataResult result = service.execute(new ExportMemberDataCommand(group, ana.id(), MANAGER));

        assertThat(result.whatsappCollectionConsent()).isFalse();
        assertThat(result.consentUpdatedAt()).isNull();
        assertThat(result.accountEmail()).isNull();
        assertThat(result.invitations()).isEmpty();
    }

    @Test
    void aMemberOfAnotherGroupIsNotFoundAndNothingIsRecorded() {
        MemberId stranger = MemberId.newId();
        when(loadMember.findByIdAndGroup(stranger, group)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new ExportMemberDataCommand(group, stranger, MANAGER)))
                .isInstanceOf(MemberNotFoundException.class);
        verifyNoInteractions(saveAudit, identity);
    }

    @Test
    void aNonManagerExportsNothing() {
        doThrow(new SecurityException("não é gestor")).when(managerAccess).requireManager(MANAGER, group);

        assertThatThrownBy(() -> service.execute(new ExportMemberDataCommand(group, MemberId.newId(), MANAGER)))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(loadMember, loadConsent, identity, saveAudit);
    }
}
