package com.futgestorapi.member.adapter.in.web.mapper;

import com.futgestorapi.member.adapter.in.web.dto.request.ChangeMemberStatusRequest;
import com.futgestorapi.member.adapter.in.web.dto.request.RegisterMemberRequest;
import com.futgestorapi.member.adapter.in.web.dto.response.MemberResponse;
import com.futgestorapi.member.application.command.ChangeMemberStatusCommand;
import com.futgestorapi.member.application.command.RegisterMemberCommand;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.member.domain.model.MemberStatusAction;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MemberWebMapperTest {

    private final GroupId group = new GroupId(UUID.randomUUID());

    @Test
    void registerRequestBecomesACommandWithGroupAndRequester() {
        RegisterMemberRequest request = new RegisterMemberRequest(
                "João", "98991234567", MemberPosition.GOALKEEPER, LocalDate.of(2005, 3, 12), "obs");

        RegisterMemberCommand command = MemberWebMapper.toCommand(request, group, "gestor@it.test");

        assertThat(command.groupId()).isEqualTo(group);
        assertThat(command.requestedBy()).isEqualTo("gestor@it.test");
        assertThat(command.fullName()).isEqualTo("João");
        assertThat(command.position()).isEqualTo(MemberPosition.GOALKEEPER);
    }

    @Test
    void statusRequestBecomesACommandWithTheAction() {
        MemberId id = MemberId.newId();

        ChangeMemberStatusCommand command = MemberWebMapper.toCommand(
                new ChangeMemberStatusRequest(MemberStatusAction.DEACTIVATE), group, id, "gestor@it.test");

        assertThat(command.memberId()).isEqualTo(id);
        assertThat(command.action()).isEqualTo(MemberStatusAction.DEACTIVATE);
    }

    @Test
    void responseExposesPlainValuesAndNoGroupId() {
        MemberId id = MemberId.newId();
        MemberResult result = new MemberResult(id, group, "Ana", "98991234567", MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 5), null, MemberStatus.ACTIVE, true);

        MemberResponse response = MemberWebMapper.toResponse(result);

        assertThat(response.id()).isEqualTo(id.value());
        assertThat(response.fullName()).isEqualTo("Ana");
        assertThat(response.hasLogin()).isTrue();
        assertThat(response.toString()).doesNotContain("98991234567");
    }
}
