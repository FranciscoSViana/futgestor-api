package com.futgestorapi.event.adapter.in.web.controller;

import com.futgestorapi.event.adapter.in.web.dto.response.EventAgendaItemResponse;
import com.futgestorapi.event.adapter.in.web.mapper.EventAgendaWebMapper;
import com.futgestorapi.event.application.command.ListEventAgendaCommand;
import com.futgestorapi.event.application.port.in.ListEventAgendaUseCase;
import com.futgestorapi.shared.tenant.TenantContext;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Agenda de eventos para qualquer membro do grupo (só leitura, sem custos). A gestão continua em
 * {@link EventController}, só para gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/events")
public class EventAgendaController {

    private final ListEventAgendaUseCase listAgenda;

    public EventAgendaController(ListEventAgendaUseCase listAgenda) {
        this.listAgenda = listAgenda;
    }

    @GetMapping("/agenda")
    public List<EventAgendaItemResponse> agenda(Authentication authentication) {
        return listAgenda.execute(new ListEventAgendaCommand(TenantContext.require(), authentication.getName()))
                .stream()
                .map(EventAgendaWebMapper::toResponse)
                .toList();
    }
}
