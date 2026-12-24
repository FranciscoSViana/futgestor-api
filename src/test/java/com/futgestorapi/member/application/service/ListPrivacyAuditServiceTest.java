package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.ListPrivacyAuditCommand;
import com.futgestorapi.member.application.port.out.ListMembersPort;
import com.futgestorapi.member.application.port.out.ListPrivacyAuditPort;
import com.futgestorapi.member.application.result.PrivacyAuditEntryResult;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.PrivacyAuditAction;
import com.futgestorapi.member.domain.model.PrivacyAuditEntry;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListPrivacyAuditServiceTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final ListPrivacyAuditPort audit = mock(ListPrivacyAuditPort.class);
    private final ListMembersPort members = mock(ListMembersPort.class);
    private final ListPrivacyAuditService service = new ListPrivacyAuditService(managerAccess, audit, members);

    @Test
    void showsTheCurrentNameOfEachMemberAndAPlaceholderForUnknownOnes() {
        Member ana = Member.register(group, "Ana Souza", null, MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null);
        MemberId ghost = MemberId.newId();
        Instant at = Instant.parse("2026-12-24T10:00:00Z");
        when(members.findByGroup(group)).thenReturn(List.of(ana));
        when(audit.findLatestByGroup(group)).thenReturn(List.of(
                PrivacyAuditEntry.of(group, ana.id(), PrivacyAuditAction.EXPORT, MANAGER, at),
                PrivacyAuditEntry.of(group, ghost, PrivacyAuditAction.ANONYMIZE, MANAGER, at)));

        List<PrivacyAuditEntryResult> result = service.execute(new ListPrivacyAuditCommand(group, MANAGER));

        assertThat(result).hasSize(2);
        assertThat(result.get(0).memberName()).isEqualTo("Ana Souza");
        assertThat(result.get(0).action()).isEqualTo("EXPORT");
        assertThat(result.get(1).memberName()).isEqualTo("(membro não encontrado)");
    }

    @Test
    void aNonManagerSeesNothing() {
        doThrow(new SecurityException("não é gestor")).when(managerAccess).requireManager(MANAGER, group);

        assertThatThrownBy(() -> service.execute(new ListPrivacyAuditCommand(group, MANAGER)))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(audit, members);
    }
}
