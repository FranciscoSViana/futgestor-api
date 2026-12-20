package com.futgestorapi.venue.adapter.in.web.controller;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantContext;
import com.futgestorapi.venue.adapter.in.web.dto.request.ChangeVenueRentRequest;
import com.futgestorapi.venue.adapter.in.web.dto.request.ChangeVenueStatusRequest;
import com.futgestorapi.venue.adapter.in.web.dto.request.CreateVenueRequest;
import com.futgestorapi.venue.adapter.in.web.dto.request.RenameVenueRequest;
import com.futgestorapi.venue.adapter.in.web.dto.response.VenueResponse;
import com.futgestorapi.venue.adapter.in.web.mapper.VenueWebMapper;
import com.futgestorapi.venue.application.port.in.*;
import com.futgestorapi.venue.domain.model.VenueId;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Quadras do grupo. Escrever exige gestor; ler, qualquer membro (o filtro de tenant já valida a participação).
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/venues")
public class VenueController {

    private final CreateVenueUseCase createVenue;
    private final RenameVenueUseCase renameVenue;
    private final ChangeVenueRentUseCase changeVenueRent;
    private final ChangeVenueStatusUseCase changeVenueStatus;
    private final GetVenueUseCase getVenue;
    private final ListVenuesUseCase listVenues;

    public VenueController(
            CreateVenueUseCase createVenue,
            RenameVenueUseCase renameVenue,
            ChangeVenueRentUseCase changeVenueRent,
            ChangeVenueStatusUseCase changeVenueStatus,
            GetVenueUseCase getVenue,
            ListVenuesUseCase listVenues) {
        this.createVenue = createVenue;
        this.renameVenue = renameVenue;
        this.changeVenueRent = changeVenueRent;
        this.changeVenueStatus = changeVenueStatus;
        this.getVenue = getVenue;
        this.listVenues = listVenues;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VenueResponse create(@Valid @RequestBody CreateVenueRequest request, Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return VenueWebMapper.toResponse(
                createVenue.execute(VenueWebMapper.toCommand(groupId, request, authentication.getName())));
    }

    @PutMapping("/{id}")
    public VenueResponse rename(
            @PathVariable UUID id, @Valid @RequestBody RenameVenueRequest request, Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return VenueWebMapper.toResponse(renameVenue.execute(
                VenueWebMapper.toCommand(groupId, new VenueId(id), request, authentication.getName())));
    }

    @PutMapping("/{id}/rent")
    public VenueResponse changeRent(
            @PathVariable UUID id, @Valid @RequestBody ChangeVenueRentRequest request, Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return VenueWebMapper.toResponse(changeVenueRent.execute(
                VenueWebMapper.toCommand(groupId, new VenueId(id), request, authentication.getName())));
    }

    @PostMapping("/{id}/status")
    public VenueResponse changeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody ChangeVenueStatusRequest request,
            Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return VenueWebMapper.toResponse(changeVenueStatus.execute(
                VenueWebMapper.toCommand(groupId, new VenueId(id), request, authentication.getName())));
    }

    @GetMapping
    public List<VenueResponse> list() {
        return listVenues.execute(TenantContext.require()).stream()
                .map(VenueWebMapper::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public VenueResponse get(@PathVariable UUID id) {
        return VenueWebMapper.toResponse(getVenue.execute(TenantContext.require(), new VenueId(id)));
    }
}
