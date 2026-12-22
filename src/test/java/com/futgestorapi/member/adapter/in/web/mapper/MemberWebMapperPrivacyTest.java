package com.futgestorapi.member.adapter.in.web.mapper;

import com.futgestorapi.member.adapter.in.web.dto.response.MemberResponse;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MemberWebMapperPrivacyTest {

    private final MemberResult result = new MemberResult(
            new MemberId(UUID.randomUUID()), new GroupId(UUID.randomUUID()), "Ana Souza", "98991234567",
            MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), "Paga no dia 5", MemberStatus.ACTIVE, true);

    @Test
    void managerGetsPhoneAndNotes() {
        MemberResponse response = MemberWebMapper.toResponse(result, true, true);

        assertThat(response.phone()).isEqualTo("98991234567");
        assertThat(response.notes()).isEqualTo("Paga no dia 5");
    }

    @Test
    void ordinaryMemberGetsNeitherPhoneNorNotesOfOthers() {
        MemberResponse response = MemberWebMapper.toResponse(result, false, false);

        assertThat(response.phone()).isNull();
        assertThat(response.notes()).isNull();
        assertThat(response.fullName()).isEqualTo("Ana Souza");
        assertThat(response.hasLogin()).isTrue();
    }

    @Test
    void theOwnerSeesHisPhoneButNotTheManagersNotes() {
        MemberResponse response = MemberWebMapper.toResponse(result, true, false);

        assertThat(response.phone()).isEqualTo("98991234567");
        assertThat(response.notes()).isNull();
    }

    @Test
    void theOldOverloadKeepsReturningEverything() {
        MemberResponse response = MemberWebMapper.toResponse(result);

        assertThat(response.phone()).isNotNull();
        assertThat(response.notes()).isNotNull();
    }
}
