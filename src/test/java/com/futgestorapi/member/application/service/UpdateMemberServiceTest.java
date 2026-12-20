package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.UpdateMemberCommand;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UpdateMemberServiceTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final LocalDate JOINED = LocalDate.of(2005, 3, 12);
    private static final String MANAGER = "gestor@it.test";

    private final LoadMemberPort loadMemberPort = mock(LoadMemberPort.class);
    private final SaveMemberPort saveMemberPort = mock(SaveMemberPort.class);
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final UpdateMemberService service = new UpdateMemberService(loadMemberPort, saveMemberPort, managerAccess);

    @Test
    void updatesDetailsAndKeepsStatus() {
        Member existing = Member.register(GROUP, "João", null, MemberPosition.OUTFIELD, JOINED, null).putOnLeave();
        when(loadMemberPort.findByIdAndGroup(existing.id(), GROUP)).thenReturn(Optional.of(existing));
        when(saveMemberPort.save(any(Member.class))).thenAnswer(call -> call.getArgument(0));

        MemberResult result = service.execute(new UpdateMemberCommand(
                GROUP, existing.id(), "João Souza", "98991234567", MemberPosition.GOALKEEPER, JOINED, "obs", MANAGER));

        assertThat(result.id()).isEqualTo(existing.id());
        assertThat(result.fullName()).isEqualTo("João Souza");
        assertThat(result.position()).isEqualTo(MemberPosition.GOALKEEPER);
        assertThat(result.status()).isEqualTo(MemberStatus.ON_LEAVE);
        verify(managerAccess).requireManager(MANAGER, GROUP);
    }

    @Test
    void unknownMemberOrMemberOfAnotherGroupIsNotFound() {
        Member other = Member.register(GROUP, "João", null, MemberPosition.OUTFIELD, JOINED, null);
        when(loadMemberPort.findByIdAndGroup(other.id(), GROUP)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new UpdateMemberCommand(
                GROUP, other.id(), "Novo", null, MemberPosition.OUTFIELD, JOINED, null, MANAGER)))
                .isInstanceOf(MemberNotFoundException.class);

        verify(saveMemberPort, never()).save(any());
    }

    @Test
    void nonManagerCannotUpdateAndNothingIsLoadedOrSaved() {
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());
        Member existing = Member.register(GROUP, "João", null, MemberPosition.OUTFIELD, JOINED, null);

        assertThatThrownBy(() -> service.execute(new UpdateMemberCommand(
                GROUP, existing.id(), "Novo", null, MemberPosition.OUTFIELD, JOINED, null, "comum@it.test")))
                .isInstanceOf(IllegalStateException.class);

        verify(loadMemberPort, never()).findByIdAndGroup(any(), any());
        verify(saveMemberPort, never()).save(any());
    }
}
