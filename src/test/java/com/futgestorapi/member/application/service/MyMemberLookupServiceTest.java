package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.port.out.LoadMemberByUserPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.UserIdLookup;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class MyMemberLookupServiceTest {

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UserIdLookup userIdLookup = mock(UserIdLookup.class);
    private final LoadMemberByUserPort loadMemberByUser = mock(LoadMemberByUserPort.class);
    private final MyMemberLookupService service = new MyMemberLookupService(userIdLookup, loadMemberByUser);

    @Test
    void givesTheIdOfTheMemberLinkedToTheAccount() {
        UUID userId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        Member member = mock(Member.class);
        when(member.id()).thenReturn(new MemberId(memberId));
        when(userIdLookup.findUserId("ana@web.test")).thenReturn(Optional.of(userId));
        when(loadMemberByUser.findByGroupAndUser(group, userId)).thenReturn(Optional.of(member));

        assertThat(service.findMemberId(group, "ana@web.test")).contains(memberId);
    }

    @Test
    void isEmptyWhenTheAccountHasNoLinkedMemberInTheGroup() {
        UUID userId = UUID.randomUUID();
        when(userIdLookup.findUserId("ana@web.test")).thenReturn(Optional.of(userId));
        when(loadMemberByUser.findByGroupAndUser(group, userId)).thenReturn(Optional.empty());

        assertThat(service.findMemberId(group, "ana@web.test")).isEmpty();
    }

    @Test
    void isEmptyWhenTheUsernameIsUnknown() {
        when(userIdLookup.findUserId("x@web.test")).thenReturn(Optional.empty());

        assertThat(service.findMemberId(group, "x@web.test")).isEmpty();
        verifyNoInteractions(loadMemberByUser);
    }
}
