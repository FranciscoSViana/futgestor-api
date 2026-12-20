package com.futgestorapi.plan.adapter.in.web.controller;

import com.futgestorapi.plan.adapter.in.web.dto.request.AdjustSurchargeAmountRequest;
import com.futgestorapi.plan.adapter.in.web.dto.request.ChangeSurchargeExemptionRequest;
import com.futgestorapi.plan.adapter.in.web.dto.request.CreateSurchargeRequest;
import com.futgestorapi.plan.adapter.in.web.dto.request.DeactivateSurchargeRequest;
import com.futgestorapi.plan.adapter.in.web.dto.response.SurchargeResponse;
import com.futgestorapi.plan.adapter.in.web.mapper.SurchargeWebMapper;
import com.futgestorapi.plan.application.port.in.*;
import com.futgestorapi.plan.domain.model.SurchargeId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Acréscimos do grupo (churrasco, confraternização etc.). Escrever exige gestor; ler, qualquer membro.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/surcharges")
public class SurchargeController {

    private final CreateSurchargeUseCase createSurcharge;
    private final AdjustSurchargeAmountUseCase adjustSurchargeAmount;
    private final DeactivateSurchargeUseCase deactivateSurcharge;
    private final ChangeSurchargeExemptionUseCase changeSurchargeExemption;
    private final GetSurchargeUseCase getSurcharge;
    private final ListSurchargesUseCase listSurcharges;

    public SurchargeController(
            CreateSurchargeUseCase createSurcharge,
            AdjustSurchargeAmountUseCase adjustSurchargeAmount,
            DeactivateSurchargeUseCase deactivateSurcharge,
            ChangeSurchargeExemptionUseCase changeSurchargeExemption,
            GetSurchargeUseCase getSurcharge,
            ListSurchargesUseCase listSurcharges) {
        this.createSurcharge = createSurcharge;
        this.adjustSurchargeAmount = adjustSurchargeAmount;
        this.deactivateSurcharge = deactivateSurcharge;
        this.changeSurchargeExemption = changeSurchargeExemption;
        this.getSurcharge = getSurcharge;
        this.listSurcharges = listSurcharges;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SurchargeResponse create(@Valid @RequestBody CreateSurchargeRequest request, Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return SurchargeWebMapper.toResponse(
                createSurcharge.execute(SurchargeWebMapper.toCommand(groupId, request, authentication.getName())));
    }

    @PutMapping("/{id}/amount")
    public SurchargeResponse adjustAmount(
            @PathVariable UUID id,
            @Valid @RequestBody AdjustSurchargeAmountRequest request,
            Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return SurchargeWebMapper.toResponse(adjustSurchargeAmount.execute(
                SurchargeWebMapper.toCommand(groupId, new SurchargeId(id), request, authentication.getName())));
    }

    @PostMapping("/{id}/deactivate")
    public SurchargeResponse deactivate(
            @PathVariable UUID id,
            @Valid @RequestBody DeactivateSurchargeRequest request,
            Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return SurchargeWebMapper.toResponse(deactivateSurcharge.execute(
                SurchargeWebMapper.toCommand(groupId, new SurchargeId(id), request, authentication.getName())));
    }

    @PostMapping("/{id}/exemptions")
    public SurchargeResponse changeExemption(
            @PathVariable UUID id,
            @Valid @RequestBody ChangeSurchargeExemptionRequest request,
            Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return SurchargeWebMapper.toResponse(changeSurchargeExemption.execute(
                SurchargeWebMapper.toCommand(groupId, new SurchargeId(id), request, authentication.getName())));
    }

    @GetMapping
    public List<SurchargeResponse> list() {
        return listSurcharges.execute(TenantContext.require()).stream()
                .map(SurchargeWebMapper::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public SurchargeResponse get(@PathVariable UUID id) {
        return SurchargeWebMapper.toResponse(getSurcharge.execute(TenantContext.require(), new SurchargeId(id)));
    }
}
