package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GenerateMonthForAllGroupsCommand;
import com.futgestorapi.billing.application.result.GenerateMonthChargesResult;
import com.futgestorapi.billing.application.result.GenerateMonthForAllGroupsResult;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ActiveGroupIdsLookup;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class GenerateMonthForAllGroupsServiceTest {

    private static final YearMonth MONTH = YearMonth.of(2027, 1);

    private final ActiveGroupIdsLookup activeGroups = mock(ActiveGroupIdsLookup.class);
    private final MonthChargesIssuingService issuing = mock(MonthChargesIssuingService.class);
    private final GenerateMonthForAllGroupsService service = new GenerateMonthForAllGroupsService(activeGroups, issuing);

    private final GroupId first = new GroupId(UUID.randomUUID());
    private final GroupId second = new GroupId(UUID.randomUUID());
    private final GroupId third = new GroupId(UUID.randomUUID());

    @Test
    void aFailingGroupDoesNotStopTheOthers() {
        when(activeGroups.findAllActiveGroupIds()).thenReturn(List.of(first, second, third));
        when(issuing.issue(first, MONTH)).thenReturn(new GenerateMonthChargesResult(MONTH, 3, 0, new BigDecimal("210.00")));
        when(issuing.issue(second, MONTH)).thenThrow(new IllegalStateException("falha simulada"));
        when(issuing.issue(third, MONTH)).thenReturn(new GenerateMonthChargesResult(MONTH, 2, 1, new BigDecimal("140.00")));

        GenerateMonthForAllGroupsResult result = service.execute(new GenerateMonthForAllGroupsCommand(MONTH));

        assertThat(result.groups()).isEqualTo(3);
        assertThat(result.failedGroups()).isEqualTo(1);
        assertThat(result.chargesCreated()).isEqualTo(5);
        verify(issuing).issue(third, MONTH);
    }

    @Test
    void noActiveGroupsMeansNothingToDo() {
        when(activeGroups.findAllActiveGroupIds()).thenReturn(List.of());

        GenerateMonthForAllGroupsResult result = service.execute(new GenerateMonthForAllGroupsCommand(MONTH));

        assertThat(result.groups()).isZero();
        assertThat(result.failedGroups()).isZero();
        assertThat(result.chargesCreated()).isZero();
    }
}
