package com.futgestorapi.event.adapter.in.web.controller;

import com.futgestorapi.event.adapter.in.web.dto.request.SaveEventRequest;
import com.futgestorapi.event.adapter.in.web.dto.request.SetEventParticipantsRequest;
import com.futgestorapi.event.adapter.in.web.dto.response.BillEventResponse; // NOVO
import com.futgestorapi.event.adapter.in.web.dto.response.EventResponse;
import com.futgestorapi.event.adapter.in.web.dto.response.EventSplitResponse; // NOVO
import com.futgestorapi.event.adapter.in.web.dto.response.EventSummaryResponse;
import com.futgestorapi.event.adapter.in.web.mapper.EventWebMapper;
import com.futgestorapi.event.application.command.BillEventCommand; // NOVO
import com.futgestorapi.event.application.command.GetEventCommand;
import com.futgestorapi.event.application.command.ListEventsCommand;
import com.futgestorapi.event.application.command.PreviewEventSplitCommand; // NOVO
import com.futgestorapi.event.application.port.in.*;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Eventos do grupo (churrasco, jogo, confraternização), a lista de participantes e o rateio. Só para gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/events")
public class EventController {

    private final CreateEventUseCase createEvent;
    private final UpdateEventUseCase updateEvent;
    private final SetEventParticipantsUseCase setParticipants;
    private final GetEventUseCase getEvent;
    private final ListEventsUseCase listEvents;
    private final PreviewEventSplitUseCase previewSplit; // NOVO
    private final BillEventUseCase billEvent; // NOVO

    public EventController(
            CreateEventUseCase createEvent, UpdateEventUseCase updateEvent,
            SetEventParticipantsUseCase setParticipants, GetEventUseCase getEvent, ListEventsUseCase listEvents,
            PreviewEventSplitUseCase previewSplit, BillEventUseCase billEvent) { // NOVO
        this.createEvent = createEvent;
        this.updateEvent = updateEvent;
        this.setParticipants = setParticipants;
        this.getEvent = getEvent;
        this.listEvents = listEvents;
        this.previewSplit = previewSplit; // NOVO
        this.billEvent = billEvent; // NOVO
    }

    @PostMapping
    public ResponseEntity<EventResponse> create(
            @Valid @RequestBody SaveEventRequest request, Authentication authentication) {
        EventResponse body = EventWebMapper.toResponse(createEvent.execute(
                EventWebMapper.toCreateCommand(TenantContext.require(), request, authentication.getName())));
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @GetMapping
    public List<EventSummaryResponse> list(Authentication authentication) {
        return listEvents.execute(new ListEventsCommand(TenantContext.require(), authentication.getName()))
                .stream()
                .map(EventWebMapper::toSummaryResponse)
                .toList();
    }

    @GetMapping("/{eventId}")
    public EventResponse get(@PathVariable UUID eventId, Authentication authentication) {
        return EventWebMapper.toResponse(getEvent.execute(
                new GetEventCommand(TenantContext.require(), eventId, authentication.getName())));
    }

    @PutMapping("/{eventId}")
    public EventResponse update(
            @PathVariable UUID eventId, @Valid @RequestBody SaveEventRequest request,
            Authentication authentication) {
        return EventWebMapper.toResponse(updateEvent.execute(
                EventWebMapper.toUpdateCommand(TenantContext.require(), eventId, request, authentication.getName())));
    }

    @PutMapping("/{eventId}/participants")
    public EventResponse setParticipants(
            @PathVariable UUID eventId, @Valid @RequestBody SetEventParticipantsRequest request,
            Authentication authentication) {
        return EventWebMapper.toResponse(setParticipants.execute(
                EventWebMapper.toParticipantsCommand(
                        TenantContext.require(), eventId, request, authentication.getName())));
    }

    /**
     * Mostra quanto cada participante pagaria, sem gerar nada.
     */
    @GetMapping("/{eventId}/split") // NOVO
    public EventSplitResponse split(@PathVariable UUID eventId, Authentication authentication) { // NOVO
        return EventWebMapper.toSplitResponse(previewSplit.execute( // NOVO
                new PreviewEventSplitCommand(TenantContext.require(), eventId, authentication.getName()))); // NOVO
    } // NOVO

    /**
     * Gera uma cobrança por participante no mês do evento. Só uma vez, a menos que sejam canceladas.
     */
    @PostMapping("/{eventId}/charges") // NOVO
    public ResponseEntity<BillEventResponse> bill(@PathVariable UUID eventId, Authentication authentication) { // NOVO
        BillEventResponse body = EventWebMapper.toBillResponse(billEvent.execute( // NOVO
                new BillEventCommand(TenantContext.require(), eventId, authentication.getName()))); // NOVO
        return ResponseEntity.status(HttpStatus.CREATED).body(body); // NOVO
    } // NOVO
}
