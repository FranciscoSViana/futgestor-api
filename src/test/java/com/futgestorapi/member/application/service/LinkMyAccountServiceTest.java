package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.LinkMyAccountCommand;
import com.futgestorapi.member.application.port.out.LoadMemberByUserPort;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.exception.AccountAlreadyLinkedException;
import com.futgestorapi.member.domain.exception.MemberAlreadyLinkedException;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.exception.UserAccountNotFoundException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.UserIdLookup;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LinkMyAccountServiceTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final String MANAGER = "gestor@it.test";

    private final UUID myUserId = UUID.randomUUID();
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final UserIdLookup userIdLookup = mock(UserIdLookup.class);
    private final LoadMemberPort loadMemberPort = mock(LoadMemberPort.class);
    private final LoadMemberByUserPort loadMemberByUserPort = mock(LoadMemberByUserPort.class);
    private final SaveMemberPort saveMemberPort = mock(SaveMemberPort.class);
    private final LinkMyAccountService service = new LinkMyAccountService(
            managerAccess, userIdLookup, loadMemberPort, loadMemberByUserPort, saveMemberPort);

    private Member member(String name) {
        Member member = Member.register(GROUP, name, null, MemberPosition.OUTFIELD, LocalDate.of(2005, 3, 12), null);
        when(loadMemberPort.findByIdAndGroup(member.id(), GROUP)).thenReturn(Optional.of(member));
        return member;
    }

    private void accountExists() {
        when(userIdLookup.findUserId(MANAGER)).thenReturn(Optional.of(myUserId));
        when(loadMemberByUserPort.findByGroupAndUser(GROUP, myUserId)).thenReturn(Optional.empty());
        when(saveMemberPort.save(any(Member.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void managerLinksHisOwnAccountToTheMember() {
        Member me = member("Francisco");
        accountExists();

        service.execute(new LinkMyAccountCommand(GROUP, me.id(), MANAGER));

        ArgumentCaptor<Member> saved = ArgumentCaptor.forClass(Member.class);
        verify(saveMemberPort).save(saved.capture());
        assertThat(saved.getValue().hasLogin()).isTrue();
        verify(managerAccess).requireManager(MANAGER, GROUP);
    }

    @Test
    void repeatingTheSameLinkIsAllowedAndWritesNothing() {
        Member me = member("Francisco").linkToUser(myUserId);
        when(loadMemberPort.findByIdAndGroup(me.id(), GROUP)).thenReturn(Optional.of(me));
        when(userIdLookup.findUserId(MANAGER)).thenReturn(Optional.of(myUserId));
        when(loadMemberByUserPort.findByGroupAndUser(GROUP, myUserId)).thenReturn(Optional.of(me));

        var result = service.execute(new LinkMyAccountCommand(GROUP, me.id(), MANAGER));

        assertThat(result.id()).isEqualTo(me.id());
        verify(saveMemberPort, never()).save(any());
    }

    @Test
    void accountAlreadyLinkedToAnotherMemberIsRejected() {
        Member other = member("Outro").linkToUser(myUserId);
        Member target = member("Francisco");
        when(userIdLookup.findUserId(MANAGER)).thenReturn(Optional.of(myUserId));
        when(loadMemberByUserPort.findByGroupAndUser(GROUP, myUserId)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.execute(new LinkMyAccountCommand(GROUP, target.id(), MANAGER)))
                .isInstanceOf(AccountAlreadyLinkedException.class);

        verify(saveMemberPort, never()).save(any());
    }

    @Test
    void memberThatAlreadyBelongsToAnotherAccountIsRejected() {
        Member taken = member("Francisco").linkToUser(UUID.randomUUID());
        when(loadMemberPort.findByIdAndGroup(taken.id(), GROUP)).thenReturn(Optional.of(taken));
        accountExists();

        assertThatThrownBy(() -> service.execute(new LinkMyAccountCommand(GROUP, taken.id(), MANAGER)))
                .isInstanceOf(MemberAlreadyLinkedException.class);

        verify(saveMemberPort, never()).save(any());
    }

    @Test
    void unknownMemberIsNotFound() {
        Member ghost = Member.register(GROUP, "Fantasma", null, MemberPosition.OUTFIELD, LocalDate.of(2005, 3, 12), null);
        when(loadMemberPort.findByIdAndGroup(ghost.id(), GROUP)).thenReturn(Optional.empty());
        accountExists();

        assertThatThrownBy(() -> service.execute(new LinkMyAccountCommand(GROUP, ghost.id(), MANAGER)))
                .isInstanceOf(MemberNotFoundException.class);
    }

    @Test
    void unknownAccountIsNotFound() {
        Member me = member("Francisco");
        when(userIdLookup.findUserId(MANAGER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new LinkMyAccountCommand(GROUP, me.id(), MANAGER)))
                .isInstanceOf(UserAccountNotFoundException.class);

        verify(saveMemberPort, never()).save(any());
    }

    @Test
    void nonManagerCannotLinkAnything() {
        Member me = member("Francisco");
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(new LinkMyAccountCommand(GROUP, me.id(), "comum@it.test")))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(userIdLookup, loadMemberByUserPort, saveMemberPort);
    }
}
