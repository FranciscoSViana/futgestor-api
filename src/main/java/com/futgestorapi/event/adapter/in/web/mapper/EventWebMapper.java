package com.futgestorapi.event.adapter.in.web.mapper;

import com.futgestorapi.event.adapter.in.web.dto.request.SaveEventRequest;
import com.futgestorapi.event.adapter.in.web.dto.request.SetEventParticipantsRequest;
import com.futgestorapi.event.adapter.in.web.dto.response.*;
import com.futgestorapi.event.application.command.CreateEventCommand;
import com.futgestorapi.event.application.command.SetEventParticipantsCommand;
import com.futgestorapi.event.application.command.UpdateEventCommand;
import com.futgestorapi.event.application.result.BillEventResult; // NOVO
import com.futgestorapi.event.application.result.EventResult;
import com.futgestorapi.event.application.result.EventSplitResult; // NOVO
import com.futgestorapi.event.application.result.EventSummaryResult;
import com.futgestorapi.event.domain.model.EventParticipant;
import com.futgestorapi.event.domain.model.EventType;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;
import java.util.UUID;

public final class EventWebMapper {

    private EventWebMapper() {
    }

    public static CreateEventCommand toCreateCommand(GroupId groupId, SaveEventRequest request, String requestedBy) {
        return new CreateEventCommand(
                groupId, EventType.parse(request.type()), request.title(), request.date(), request.location(),
                request.notes(), request.totalCost(), requestedBy);
    }

    public static UpdateEventCommand toUpdateCommand(
            GroupId groupId, UUID eventId, SaveEventRequest request, String requestedBy) {
        return new UpdateEventCommand(
                groupId, eventId, EventType.parse(request.type()), request.title(), request.date(),
                request.location(), request.notes(), request.totalCost(), requestedBy);
    }

    public static SetEventParticipantsCommand toParticipantsCommand(
            GroupId groupId, UUID eventId, SetEventParticipantsRequest request, String requestedBy) {
        List<EventParticipant> participants = request.participants().stream()
                .map(participant -> new EventParticipant(participant.memberId(), participant.weight()))
                .toList();
        return new SetEventParticipantsCommand(groupId, eventId, participants, requestedBy);
    }

    public static EventResponse toResponse(EventResult result) {
        return new EventResponse(
                result.id(), result.type().name(), result.title(), result.date(), result.location(), result.notes(),
                result.totalCost(),
                result.participants().stream()
                        .map(participant -> new EventParticipantResponse(
                                participant.memberId(), participant.memberName(), participant.weight()))
                        .toList());
    }

    public static EventSummaryResponse toSummaryResponse(EventSummaryResult result) {
        return new EventSummaryResponse(
                result.id(), result.type().name(), result.title(), result.date(), result.totalCost(),
                result.participantCount());
    }

    public static EventSplitResponse toSplitResponse(EventSplitResult result) { // NOVO
        return new EventSplitResponse( // NOVO
                result.eventId(), result.title(), result.date(), result.totalCost(), // NOVO
                result.shares().stream() // NOVO
                        .map(share -> new EventShareResponse( // NOVO
                                share.memberId(), share.memberName(), share.weight(), share.amount())) // NOVO
                        .toList()); // NOVO
    } // NOVO

    public static BillEventResponse toBillResponse(BillEventResult result) { // NOVO
        return new BillEventResponse(result.chargesCreated(), result.totalCharged()); // NOVO
    } // NOVO
}
