package com.futgestorapi.event.application.service;

import com.futgestorapi.billing.application.command.GetEventChargesSummaryCommand;
import com.futgestorapi.billing.application.port.in.GetEventChargesSummaryUseCase;
import com.futgestorapi.billing.application.result.EventChargeItemResult;
import com.futgestorapi.billing.application.result.EventChargesSummaryResult;
import com.futgestorapi.event.application.command.GetEventBillingSummaryCommand;
import com.futgestorapi.event.application.port.out.LoadEventPort;
import com.futgestorapi.event.application.result.EventBillingSummaryResult;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventType;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GetEventBillingSummaryServiceTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LoadEventPort load = mock(LoadEventPort.class);
    private final GetEventChargesSummaryUseCase charges = mock(GetEventChargesSummaryUseCase.class);
    private final MemberDirectoryLookup directory = mock(MemberDirectoryLookup.class);
    private final GetEventBillingSummaryService service =
            new GetEventBillingSummaryService(managerAccess, load, charges, directory);

    private Event event() {
        return Event.create(group, EventType.BARBECUE, "Churrasco", LocalDate.of(2027, 1, 23), null, null,
                new BigDecimal("600"));
    }

    @Test
    void mergesTheEventWithItsChargesSortedByName() {
        Event event = event();
        when(load.findByIdAndGroup(any(), any())).thenReturn(Optional.of(event));
        when(directory.findAllOf(group)).thenReturn(List.of(new MemberName(ana, "Ana"), new MemberName(bruno, "Bruno")));
        when(charges.execute(any())).thenReturn(new EventChargesSummaryResult(
                event.id().value(), 2, 1, new BigDecimal("450.00"), new BigDecimal("150.00"), new BigDecimal("300.00"),
                List.of(
                        new EventChargeItemResult(bruno, new BigDecimal("300.00"), BigDecimal.ZERO, new BigDecimal("300.00"), "OPEN"),
                        new EventChargeItemResult(ana, new BigDecimal("150.00"), new BigDecimal("150.00"), BigDecimal.ZERO, "PAID"))));

        EventBillingSummaryResult result = service.execute(
                new GetEventBillingSummaryCommand(group, event.id().value(), MANAGER));

        assertThat(result.title()).isEqualTo("Churrasco");
        assertThat(result.notBilled()).isEqualByComparingTo("150.00");
        assertThat(result.chargeCount()).isEqualTo(2);
        assertThat(result.cancelledCount()).isEqualTo(1);
        assertThat(result.items()).extracting("memberName").containsExactly("Ana", "Bruno");
        verify(managerAccess).requireManager(MANAGER, group);
    }

    @Test
    void anUnknownEventIsNotFoundAndBillingIsNotAsked() {
        when(load.findByIdAndGroup(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new GetEventBillingSummaryCommand(group, UUID.randomUUID(), MANAGER)))
                .isInstanceOf(NotFoundException.class);
        verify(charges, never()).execute(any(GetEventChargesSummaryCommand.class));
    }
}
