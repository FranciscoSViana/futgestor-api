package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.command.EndFeeExemptionCommand;
import com.futgestorapi.plan.application.command.GrantFeeExemptionCommand;
import com.futgestorapi.plan.application.port.out.ListFeeExemptionsPort;
import com.futgestorapi.plan.application.port.out.LoadFeeExemptionPort;
import com.futgestorapi.plan.application.port.out.SaveFeeExemptionPort;
import com.futgestorapi.plan.application.result.FeeExemptionResult;
import com.futgestorapi.plan.domain.exception.FeeExemptionNotFoundException;
import com.futgestorapi.plan.domain.model.MemberFeeExemption;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeeExemptionServicesTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC);
    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);
    private static final String MANAGER = "gestor@it.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID ana = UUID.randomUUID();
    private final UUID beto = UUID.randomUUID();

    @Mock
    private ManagerAccess managerAccess;

    @Mock
    private LoadFeeExemptionPort loadPort;

    @Mock
    private SaveFeeExemptionPort savePort;

    @Mock
    private ListFeeExemptionsPort listPort;

    private GrantFeeExemptionService grantService;
    private EndFeeExemptionService endService;

    @BeforeEach
    void setUp() {
        grantService = new GrantFeeExemptionService(managerAccess, savePort, CLOCK);
        endService = new EndFeeExemptionService(managerAccess, loadPort, savePort, CLOCK);
    }

    @Test
    void grantDefaultsTheStartToTheCurrentMonth() {
        when(savePort.save(any(MemberFeeExemption.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FeeExemptionResult result =
                grantService.execute(new GrantFeeExemptionCommand(group, ana, null, null, "  Lesão ", MANAGER));

        assertThat(result.from()).isEqualTo(DEC_2026);
        assertThat(result.until()).isNull();
        assertThat(result.reason()).isEqualTo("Lesão");
        assertThat(result.activeNow()).isTrue();
    }

    @Test
    void nonManagerCannotGrant() {
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> grantService.execute(
                new GrantFeeExemptionCommand(group, ana, null, null, null, "comum@it.test")))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(savePort);
    }

    @Test
    void endShortensTheExemption() {
        MemberFeeExemption exemption = MemberFeeExemption.grant(group, ana, YearMonth.of(2026, 1), null, null);
        when(loadPort.findByIdAndGroup(exemption.id(), group)).thenReturn(Optional.of(exemption));
        when(savePort.save(any(MemberFeeExemption.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FeeExemptionResult result = endService.execute(
                new EndFeeExemptionCommand(group, exemption.id(), YearMonth.of(2026, 11), MANAGER));

        assertThat(result.until()).isEqualTo(YearMonth.of(2026, 11));
        assertThat(result.activeNow()).isFalse();
    }

    @Test
    void endOfUnknownExemptionIsNotFound() {
        MemberFeeExemption exemption = MemberFeeExemption.grant(group, ana, YearMonth.of(2026, 1), null, null);
        when(loadPort.findByIdAndGroup(exemption.id(), group)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> endService.execute(
                new EndFeeExemptionCommand(group, exemption.id(), YearMonth.of(2026, 11), MANAGER)))
                .isInstanceOf(FeeExemptionNotFoundException.class);
    }

    @Test
    void listCanFilterByMember() {
        MemberFeeExemption forAna = MemberFeeExemption.grant(group, ana, YearMonth.of(2026, 1), null, null);
        MemberFeeExemption forBeto = MemberFeeExemption.grant(group, beto, YearMonth.of(2026, 3), null, null);
        when(listPort.findByGroup(group)).thenReturn(List.of(forAna, forBeto));
        ListFeeExemptionsService listService = new ListFeeExemptionsService(listPort, CLOCK);

        assertThat(listService.execute(group, null)).hasSize(2);
        assertThat(listService.execute(group, beto))
                .extracting(FeeExemptionResult::memberId)
                .containsExactly(beto);
    }
}
