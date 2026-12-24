package com.futgestorapi.event.application.service;

import com.futgestorapi.billing.application.command.GetEventChargesSummaryCommand;
import com.futgestorapi.billing.application.port.in.GetEventChargesSummaryUseCase;
import com.futgestorapi.billing.application.result.EventChargesSummaryResult;
import com.futgestorapi.event.application.command.DeleteEventCommand;
import com.futgestorapi.event.application.port.out.DeleteEventPort;
import com.futgestorapi.event.application.port.out.LoadEventPort;
import com.futgestorapi.event.domain.exception.EventHasChargesException;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventType;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DeleteEventServiceTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LoadEventPort load = mock(LoadEventPort.class);
    private final GetEventChargesSummaryUseCase charges = mock(GetEventChargesSummaryUseCase.class);
    private final DeleteEventPort delete = mock(DeleteEventPort.class);
    private final DeleteEventService service = new DeleteEventService(managerAccess, load, charges, delete);

    private Event givenEvent() {
        Event event = Event.create(group, EventType.BARBECUE, "Churrasco", LocalDate.of(2027, 1, 23), "Sede", null,
                new BigDecimal("600"));
        when(load.findByIdAndGroup(any(), eq(group))).thenReturn(Optional.of(event));
        return event;
    }

    private void givenCharges(int active, int cancelled) {
        when(charges.execute(any(GetEventChargesSummaryCommand.class))).thenReturn(new EventChargesSummaryResult(
                UUID.randomUUID(), active, cancelled, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, List.of()));
    }

    @Test
    void deletesAnEventThatNeverGeneratedCharges() {
        Event event = givenEvent();
        givenCharges(0, 0);

        service.execute(new DeleteEventCommand(group, event.id().value(), MANAGER));

        verify(managerAccess).requireManager(MANAGER, group);
        verify(delete).deleteByIdAndGroup(event.id(), group);
    }

    @Test
    void refusesWhenThereAreActiveCharges() {
        Event event = givenEvent();
        givenCharges(3, 0);

        assertThatThrownBy(() -> service.execute(new DeleteEventCommand(group, event.id().value(), MANAGER)))
                .isInstanceOf(EventHasChargesException.class);
        verifyNoInteractions(delete);
    }

    @Test
    void refusesWhenOnlyCancelledChargesRemain() {
        Event event = givenEvent();
        givenCharges(0, 2);

        assertThatThrownBy(() -> service.execute(new DeleteEventCommand(group, event.id().value(), MANAGER)))
                .isInstanceOf(EventHasChargesException.class);
        verifyNoInteractions(delete);
    }

    @Test
    void unknownEventIsNotFoundAndNothingIsDeleted() {
        when(load.findByIdAndGroup(any(), eq(group))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new DeleteEventCommand(group, UUID.randomUUID(), MANAGER)))
                .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(delete, charges);
    }

    @Test
    void aNonManagerNeverReachesTheEvent() {
        doThrow(new SecurityException("não é gestor")).when(managerAccess).requireManager(MANAGER, group);

        assertThatThrownBy(() -> service.execute(new DeleteEventCommand(group, UUID.randomUUID(), MANAGER)))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(load, charges, delete);
    }
}
