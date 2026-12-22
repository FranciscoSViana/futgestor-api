package com.futgestorapi.event.application.service;

import com.futgestorapi.billing.application.command.IssueEventChargesCommand;
import com.futgestorapi.billing.application.port.in.IssueEventChargesUseCase;
import com.futgestorapi.billing.application.result.IssueEventChargesResult;
import com.futgestorapi.event.application.command.BillEventCommand;
import com.futgestorapi.event.application.command.PreviewEventSplitCommand;
import com.futgestorapi.event.application.port.out.LoadEventPort;
import com.futgestorapi.event.application.result.BillEventResult;
import com.futgestorapi.event.application.result.EventSplitResult;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventParticipant;
import com.futgestorapi.event.domain.model.EventType;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EventSplitServicesTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();
    private final UUID carla = UUID.randomUUID();
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LoadEventPort load = mock(LoadEventPort.class);
    private final MemberDirectoryLookup directory = mock(MemberDirectoryLookup.class);
    private final IssueEventChargesUseCase billing = mock(IssueEventChargesUseCase.class);

    private final PreviewEventSplitService preview = new PreviewEventSplitService(managerAccess, load, directory);
    private final BillEventService bill = new BillEventService(preview, billing);

    private Event event(String cost, List<EventParticipant> participants) {
        return Event.create(group, EventType.BARBECUE, "Churrasco", LocalDate.of(2027, 1, 23), null, null,
                new BigDecimal(cost)).withParticipants(participants);
    }

    private void given(Event event) {
        when(load.findByIdAndGroup(any(), any())).thenReturn(Optional.of(event));
        when(directory.findAllOf(group)).thenReturn(List.of(
                new MemberName(ana, "Ana"), new MemberName(bruno, "bruno"), new MemberName(carla, "Carla")));
    }

    @Test
    void previewOrdersByNameAndSplitsByWeight() {
        Event event = event("600.00", List.of(
                new EventParticipant(carla, new BigDecimal("2")), new EventParticipant(bruno, null),
                new EventParticipant(ana, null)));
        given(event);

        EventSplitResult result = preview.execute(new PreviewEventSplitCommand(group, event.id().value(), MANAGER));

        assertThat(result.shares()).extracting("memberName").containsExactly("Ana", "bruno", "Carla");
        assertThat(result.shares().get(0).amount()).isEqualByComparingTo("150.00");
        assertThat(result.shares().get(1).amount()).isEqualByComparingTo("150.00");
        assertThat(result.shares().get(2).amount()).isEqualByComparingTo("300.00");
        assertThat(result.shares().get(2).weight()).isEqualByComparingTo("2.00");
        verify(managerAccess).requireManager(MANAGER, group);
    }

    @Test
    void previewOfAnUnknownEventIsNotFound() {
        when(load.findByIdAndGroup(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> preview.execute(new PreviewEventSplitCommand(group, UUID.randomUUID(), MANAGER)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void billSendsTheSharesAndADescriptiveLabelToBilling() {
        Event event = event("100.00", List.of(
                new EventParticipant(ana, null), new EventParticipant(bruno, null), new EventParticipant(carla, null)));
        given(event);
        when(billing.execute(any())).thenReturn(new IssueEventChargesResult(3, new BigDecimal("100.00")));

        BillEventResult result = bill.execute(new BillEventCommand(group, event.id().value(), MANAGER));

        assertThat(result.chargesCreated()).isEqualTo(3);
        assertThat(result.totalCharged()).isEqualByComparingTo("100.00");
        ArgumentCaptor<IssueEventChargesCommand> captor = ArgumentCaptor.forClass(IssueEventChargesCommand.class);
        verify(billing).execute(captor.capture());
        IssueEventChargesCommand sent = captor.getValue();
        assertThat(sent.description()).isEqualTo("Churrasco 23/01");
        assertThat(sent.eventDate()).isEqualTo(LocalDate.of(2027, 1, 23));
        assertThat(sent.eventId()).isEqualTo(event.id().value());
        assertThat(sent.requestedBy()).isEqualTo(MANAGER);
        assertThat(sent.shares()).hasSize(3);
        assertThat(sent.shares().get(0).amount()).isEqualByComparingTo("33.34");
    }

    @Test
    void billingIsNeverCalledWhenThereIsNothingToSplit() {
        Event event = event("100.00", List.of(new EventParticipant(ana, BigDecimal.ZERO)));
        given(event);

        assertThatThrownBy(() -> bill.execute(new BillEventCommand(group, event.id().value(), MANAGER)))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("EVENT_NO_PAYING_PARTICIPANTS"));
        verify(billing, never()).execute(any());
    }
}
