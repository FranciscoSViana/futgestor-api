package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.port.out.LoadMemberByUserPort;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.exception.MemberNotLinkedException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.UserIdLookup;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetMyMemberServiceTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final String USERNAME = "ana@it.test";

    private final UserIdLookup userIdLookup = mock(UserIdLookup.class);
    private final LoadMemberByUserPort loadMemberByUserPort = mock(LoadMemberByUserPort.class);
    private final GetMyMemberService service = new GetMyMemberService(userIdLookup, loadMemberByUserPort);

    @Test
    void returnsTheMemberLinkedToTheLoggedAccount() {
        UUID userId = UUID.randomUUID();
        Member member = Member.register(GROUP, "Ana Souza", null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null).linkToUser(userId);
        when(userIdLookup.findUserId(USERNAME)).thenReturn(Optional.of(userId));
        when(loadMemberByUserPort.findByGroupAndUser(GROUP, userId)).thenReturn(Optional.of(member));

        MemberResult result = service.execute(GROUP, USERNAME);

        assertThat(result.id()).isEqualTo(member.id());
        assertThat(result.hasLogin()).isTrue();
    }

    @Test
    void accountWithoutARecordInThisGroupIsNotLinked() {
        UUID userId = UUID.randomUUID();
        when(userIdLookup.findUserId(USERNAME)).thenReturn(Optional.of(userId));
        when(loadMemberByUserPort.findByGroupAndUser(GROUP, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(GROUP, USERNAME)).isInstanceOf(MemberNotLinkedException.class);
    }

    @Test
    void unknownAccountIsNotLinkedEither() {
        when(userIdLookup.findUserId(USERNAME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(GROUP, USERNAME)).isInstanceOf(MemberNotLinkedException.class);
    }
}
