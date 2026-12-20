package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.RegisterMemberCommand;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.exception.InvalidMemberDataException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RegisterMemberServiceTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final String MANAGER = "gestor@it.test";

    private final SaveMemberPort saveMemberPort = mock(SaveMemberPort.class);
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-19T15:00:00Z"), ZoneOffset.UTC);
    private final RegisterMemberService service = new RegisterMemberService(saveMemberPort, clock, managerAccess);

    RegisterMemberServiceTest() {
        when(saveMemberPort.save(any(Member.class))).thenAnswer(call -> call.getArgument(0));
    }

    private RegisterMemberCommand command(String name, String phone, LocalDate joinedOn) {
        return new RegisterMemberCommand(GROUP, name, phone, MemberPosition.OUTFIELD, joinedOn, null, MANAGER);
    }

    @Test
    void registersAnActiveMemberInTheGivenGroup() {
        MemberResult result = service.execute(command("João da Silva", "(98) 99123-4567", LocalDate.of(2005, 3, 12)));

        assertThat(result.groupId()).isEqualTo(GROUP);
        assertThat(result.status()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(result.phone()).isEqualTo("98991234567");
        assertThat(result.joinedOn()).isEqualTo(LocalDate.of(2005, 3, 12));
        assertThat(result.hasLogin()).isFalse();
        verify(managerAccess).requireManager(MANAGER, GROUP);
    }

    @Test
    void missingJoinDateDefaultsToToday() {
        assertThat(service.execute(command("Ana", null, null)).joinedOn()).isEqualTo(LocalDate.of(2026, 12, 19));
    }

    @Test
    void blankPhoneMeansNoPhone() {
        assertThat(service.execute(command("Ana", "  ", null)).phone()).isNull();
    }

    @Test
    void invalidPhoneIsRejectedAndNothingIsSaved() {
        assertThatThrownBy(() -> service.execute(command("Ana", "123", null)))
                .isInstanceOf(InvalidMemberDataException.class);

        verify(saveMemberPort, never()).save(any());
    }

    @Test
    void nonManagerCannotRegisterAndNothingIsSaved() {
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(command("Ana", null, null)))
                .isInstanceOf(IllegalStateException.class);

        verify(saveMemberPort, never()).save(any());
    }
}
