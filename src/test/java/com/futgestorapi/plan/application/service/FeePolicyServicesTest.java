package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.command.UpdateFeePolicyCommand;
import com.futgestorapi.plan.application.port.out.LoadFeePolicyPort;
import com.futgestorapi.plan.application.port.out.SaveFeePolicyPort;
import com.futgestorapi.plan.application.result.FeePolicyResult;
import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.plan.domain.model.MidMonthEntryRule;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeePolicyServicesTest {

    private final GroupId group = new GroupId(UUID.randomUUID());

    @Mock
    private ManagerAccess managerAccess;

    @Mock
    private LoadFeePolicyPort loadFeePolicyPort;

    @Mock
    private SaveFeePolicyPort saveFeePolicyPort;

    private UpdateFeePolicyService updateService;

    @BeforeEach
    void setUp() {
        updateService = new UpdateFeePolicyService(managerAccess, loadFeePolicyPort, saveFeePolicyPort);
    }

    @Test
    void getReturnsTheDefaultsWhenTheGroupNeverConfiguredAPolicy() {
        when(loadFeePolicyPort.findByGroup(group)).thenReturn(Optional.empty());

        FeePolicyResult result = new GetFeePolicyService(loadFeePolicyPort).execute(group);

        assertThat(result.goalkeeperExempt()).isTrue();
        assertThat(result.onLeaveCharged()).isFalse();
        assertThat(result.midMonthEntry()).isEqualTo(MidMonthEntryRule.PRORATED);
    }

    @Test
    void updateStartsFromTheDefaultsWhenThereIsNoStoredPolicy() {
        when(loadFeePolicyPort.findByGroup(group)).thenReturn(Optional.empty());
        when(saveFeePolicyPort.save(any(FeePolicy.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FeePolicyResult result = updateService.execute(
                new UpdateFeePolicyCommand(group, false, true, MidMonthEntryRule.FULL, "gestor@it.test"));

        assertThat(result.goalkeeperExempt()).isFalse();
        assertThat(result.onLeaveCharged()).isTrue();
        assertThat(result.midMonthEntry()).isEqualTo(MidMonthEntryRule.FULL);
    }

    @Test
    void updateReplacesTheStoredPolicy() {
        when(loadFeePolicyPort.findByGroup(group))
                .thenReturn(Optional.of(FeePolicy.defaults(group).withOnLeaveCharged(true)));
        when(saveFeePolicyPort.save(any(FeePolicy.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FeePolicyResult result = updateService.execute(
                new UpdateFeePolicyCommand(group, true, false, MidMonthEntryRule.PRORATED, "gestor@it.test"));

        assertThat(result.onLeaveCharged()).isFalse();
    }

    @Test
    void nonManagerCannotUpdate() {
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> updateService.execute(
                new UpdateFeePolicyCommand(group, true, false, MidMonthEntryRule.PRORATED, "comum@it.test")))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(loadFeePolicyPort, saveFeePolicyPort);
    }
}
