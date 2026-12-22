package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.exception.MemberAlreadyLinkedException;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MemberAccountLinkServiceTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());

    private final LoadMemberPort loadMemberPort = mock(LoadMemberPort.class);
    private final SaveMemberPort saveMemberPort = mock(SaveMemberPort.class);
    private final MemberAccountLinkService service = new MemberAccountLinkService(loadMemberPort, saveMemberPort);

    private Member member() {
        return Member.register(GROUP, "Ana Souza", null, MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null);
    }

    @Test
    void memberWithoutAccountIsLinkable() {
        Member member = member();
        when(loadMemberPort.findByIdAndGroup(any(), any())).thenReturn(Optional.of(member));

        assertThatCode(() -> service.requireLinkable(GROUP, member.id().value())).doesNotThrowAnyException();
    }

    @Test
    void memberThatAlreadyHasAnAccountIsNotLinkable() {
        Member linked = member().linkToUser(UUID.randomUUID());
        when(loadMemberPort.findByIdAndGroup(any(), any())).thenReturn(Optional.of(linked));

        assertThatThrownBy(() -> service.requireLinkable(GROUP, linked.id().value()))
                .isInstanceOf(MemberAlreadyLinkedException.class);
    }

    @Test
    void memberOutsideTheGroupDoesNotExistForThisCall() {
        when(loadMemberPort.findByIdAndGroup(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireLinkable(GROUP, UUID.randomUUID()))
                .isInstanceOf(MemberNotFoundException.class);
        assertThatThrownBy(() -> service.link(GROUP, UUID.randomUUID(), UUID.randomUUID()))
                .isInstanceOf(MemberNotFoundException.class);
        verify(saveMemberPort, never()).save(any());
    }

    @Test
    void linkSavesTheMemberWithTheAccount() {
        Member member = member();
        UUID userId = UUID.randomUUID();
        when(loadMemberPort.findByIdAndGroup(any(), any())).thenReturn(Optional.of(member));

        service.link(GROUP, member.id().value(), userId);

        ArgumentCaptor<Member> saved = ArgumentCaptor.forClass(Member.class);
        verify(saveMemberPort).save(saved.capture());
        assertThat(saved.getValue().linkedUserId()).isEqualTo(userId);
        assertThat(saved.getValue().id()).isEqualTo(member.id());
    }

    @Test
    void linkingToAnotherAccountIsRefusedByTheDomain() {
        Member linked = member().linkToUser(UUID.randomUUID());
        when(loadMemberPort.findByIdAndGroup(any(), any())).thenReturn(Optional.of(linked));

        assertThatThrownBy(() -> service.link(GROUP, linked.id().value(), UUID.randomUUID()))
                .isInstanceOf(MemberAlreadyLinkedException.class);
        verify(saveMemberPort, never()).save(any());
    }
}
