package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.port.out.ListMembersPort;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class GetAndListMembersServiceTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final LocalDate JOINED = LocalDate.of(2005, 3, 12);

    private final LoadMemberPort loadMemberPort = mock(LoadMemberPort.class);
    private final ListMembersPort listMembersPort = mock(ListMembersPort.class);
    private final GetMemberService getService = new GetMemberService(loadMemberPort);
    private final ListMembersService listService = new ListMembersService(listMembersPort);

    private Member member(String name) {
        return Member.register(GROUP, name, null, MemberPosition.OUTFIELD, JOINED, null);
    }

    @Test
    void getReturnsTheMember() {
        Member member = member("João");
        when(loadMemberPort.findByIdAndGroup(member.id(), GROUP)).thenReturn(Optional.of(member));

        assertThat(getService.execute(GROUP, member.id()).fullName()).isEqualTo("João");
    }

    @Test
    void getOfUnknownMemberIsNotFound() {
        Member ghost = member("Fantasma");
        when(loadMemberPort.findByIdAndGroup(ghost.id(), GROUP)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> getService.execute(GROUP, ghost.id())).isInstanceOf(MemberNotFoundException.class);
    }

    @Test
    void listWithoutStatusReturnsEveryone() {
        when(listMembersPort.findByGroup(GROUP)).thenReturn(List.of(member("Ana"), member("Beto")));

        assertThat(listService.execute(GROUP, null)).hasSize(2);
        verify(listMembersPort, never()).findByGroupAndStatus(GROUP, MemberStatus.ACTIVE);
    }

    @Test
    void listWithStatusFilters() {
        when(listMembersPort.findByGroupAndStatus(GROUP, MemberStatus.ACTIVE)).thenReturn(List.of(member("Ana")));

        assertThat(listService.execute(GROUP, MemberStatus.ACTIVE)).extracting("fullName").containsExactly("Ana");
        verify(listMembersPort, never()).findByGroup(GROUP);
    }
}
