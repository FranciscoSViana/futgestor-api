package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.ChangeMemberStatusCommand;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.exception.InvalidMemberStatusTransitionException;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.member.domain.model.MemberStatusAction;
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

class ChangeMemberStatusServiceTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final String MANAGER = "gestor@it.test";

    private final LoadMemberPort loadMemberPort = mock(LoadMemberPort.class);
    private final SaveMemberPort saveMemberPort = mock(SaveMemberPort.class);
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final ChangeMemberStatusService service =
            new ChangeMemberStatusService(loadMemberPort, saveMemberPort, managerAccess);

    private Member existingActiveMember() {
        Member member = Member.register(GROUP, "João", null, MemberPosition.OUTFIELD, LocalDate.of(2005, 3, 12), null);
        when(loadMemberPort.findByIdAndGroup(member.id(), GROUP)).thenReturn(Optional.of(member));
        when(saveMemberPort.save(any(Member.class))).thenAnswer(call -> call.getArgument(0));
        return member;
    }

    @Test
    void putOnLeaveChangesAndPersistsTheStatus() {
        Member member = existingActiveMember();

        var result = service.execute(
                new ChangeMemberStatusCommand(GROUP, member.id(), MemberStatusAction.PUT_ON_LEAVE, MANAGER));

        assertThat(result.status()).isEqualTo(MemberStatus.ON_LEAVE);
        verify(managerAccess).requireManager(MANAGER, GROUP);
        verify(saveMemberPort).save(any(Member.class));
    }

    @Test
    void invalidTransitionIsRejectedAndNothingIsSaved() {
        Member member = existingActiveMember();

        assertThatThrownBy(() -> service.execute(
                new ChangeMemberStatusCommand(GROUP, member.id(), MemberStatusAction.RETURN_FROM_LEAVE, MANAGER)))
                .isInstanceOf(InvalidMemberStatusTransitionException.class);

        verify(saveMemberPort, never()).save(any());
    }

    @Test
    void unknownMemberIsNotFound() {
        Member ghost = Member.register(GROUP, "Fantasma", null, MemberPosition.OUTFIELD, LocalDate.of(2005, 3, 12), null);
        when(loadMemberPort.findByIdAndGroup(ghost.id(), GROUP)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(
                new ChangeMemberStatusCommand(GROUP, ghost.id(), MemberStatusAction.DEACTIVATE, MANAGER)))
                .isInstanceOf(MemberNotFoundException.class);
    }

    @Test
    void nonManagerCannotChangeStatusAndNothingIsSaved() {
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());
        Member member = existingActiveMember();

        assertThatThrownBy(() -> service.execute(
                new ChangeMemberStatusCommand(GROUP, member.id(), MemberStatusAction.DEACTIVATE, "comum@it.test")))
                .isInstanceOf(IllegalStateException.class);

        verify(saveMemberPort, never()).save(any());
    }
}
