package com.futgestorapi.event.adapter.in.web.controller;

import com.futgestorapi.event.adapter.in.web.dto.request.SaveEventRequest;
import com.futgestorapi.event.adapter.in.web.dto.request.SetEventParticipantsRequest;
import com.futgestorapi.event.adapter.in.web.dto.response.*;
import com.futgestorapi.event.adapter.in.web.mapper.EventWebMapper;
import com.futgestorapi.event.application.command.*;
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
 * Eventos do grupo (churrasco, jogo, confraternização), a lista de participantes, o rateio e o acompanhamento das
 * cobranças. Só para gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/events")
public class EventController {

    private final CreateEventUseCase createEvent;
    private final UpdateEventUseCase updateEvent;
    private final SetEventParticipantsUseCase setParticipants;
    private final GetEventUseCase getEvent;
    private final ListEventsUseCase listEvents;
    private final PreviewEventSplitUseCase previewSplit;
    private final BillEventUseCase billEvent;
    private final GetEventBillingSummaryUseCase billingSummary; // NOVO
    private final DeleteEventUseCase deleteEvent; // NOVO

    public EventController(
            CreateEventUseCase createEvent, UpdateEventUseCase updateEvent,
            SetEventParticipantsUseCase setParticipants, GetEventUseCase getEvent, ListEventsUseCase listEvents,
            PreviewEventSplitUseCase previewSplit, BillEventUseCase billEvent,
            GetEventBillingSummaryUseCase billingSummary, DeleteEventUseCase deleteEvent) { // NOVO
        this.createEvent = createEvent;
        this.updateEvent = updateEvent;
        this.setParticipants = setParticipants;
        this.getEvent = getEvent;
        this.listEvents = listEvents;
        this.previewSplit = previewSplit;
        this.billEvent = billEvent;
        this.billingSummary = billingSummary; // NOVO
        this.deleteEvent = deleteEvent; // NOVO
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
    @GetMapping("/{eventId}/split")
    public EventSplitResponse split(@PathVariable UUID eventId, Authentication authentication) {
        return EventWebMapper.toSplitResponse(previewSplit.execute(
                new PreviewEventSplitCommand(TenantContext.require(), eventId, authentication.getName())));
    }

    /**
     * Gera uma cobrança por participante no mês do evento. Só uma vez, a menos que sejam canceladas.
     */
    @PostMapping("/{eventId}/charges")
    public ResponseEntity<BillEventResponse> bill(@PathVariable UUID eventId, Authentication authentication) {
        BillEventResponse body = EventWebMapper.toBillResponse(billEvent.execute(
                new BillEventCommand(TenantContext.require(), eventId, authentication.getName())));
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    /**
     * Quanto do evento já foi cobrado, pago e falta pagar, por participante.
     */
    @GetMapping("/{eventId}/billing-summary") // NOVO
    public EventBillingSummaryResponse billingSummary( // NOVO
                                                       @PathVariable UUID eventId, Authentication authentication) { // NOVO
        return EventWebMapper.toBillingSummaryResponse(billingSummary.execute( // NOVO
                new GetEventBillingSummaryCommand(TenantContext.require(), eventId, authentication.getName()))); // NOVO
    } // NOVO

    /**
     * Exclui o evento e os participantes. 409 (EVENT_HAS_CHARGES) se ele já gerou cobranças, mesmo canceladas.
     */
    @DeleteMapping("/{eventId}") // NOVO
    public ResponseEntity<Void> delete(@PathVariable UUID eventId, Authentication authentication) { // NOVO
        deleteEvent.execute(new DeleteEventCommand(TenantContext.require(), eventId, authentication.getName())); // NOVO
        return ResponseEntity.noContent().build(); // NOVO
    } // NOVO
}
