package com.futgestorapi.plan.adapter.in.web.controller;

import com.futgestorapi.plan.adapter.in.web.dto.request.EndFeeExemptionRequest;
import com.futgestorapi.plan.adapter.in.web.dto.request.GrantFeeExemptionRequest;
import com.futgestorapi.plan.adapter.in.web.dto.response.FeeExemptionResponse;
import com.futgestorapi.plan.adapter.in.web.mapper.FeeExemptionWebMapper;
import com.futgestorapi.plan.application.port.in.EndFeeExemptionUseCase;
import com.futgestorapi.plan.application.port.in.GrantFeeExemptionUseCase;
import com.futgestorapi.plan.application.port.in.ListFeeExemptionsUseCase;
import com.futgestorapi.plan.domain.model.ExemptionId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Isenções da mensalidade por membro. Escrever exige gestor; ler, qualquer membro.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/fee-exemptions")
public class FeeExemptionController {

    private final GrantFeeExemptionUseCase grantFeeExemption;
    private final EndFeeExemptionUseCase endFeeExemption;
    private final ListFeeExemptionsUseCase listFeeExemptions;

    public FeeExemptionController(
            GrantFeeExemptionUseCase grantFeeExemption,
            EndFeeExemptionUseCase endFeeExemption,
            ListFeeExemptionsUseCase listFeeExemptions) {
        this.grantFeeExemption = grantFeeExemption;
        this.endFeeExemption = endFeeExemption;
        this.listFeeExemptions = listFeeExemptions;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeeExemptionResponse grant(
            @Valid @RequestBody GrantFeeExemptionRequest request, Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return FeeExemptionWebMapper.toResponse(grantFeeExemption.execute(
                FeeExemptionWebMapper.toCommand(groupId, request, authentication.getName())));
    }

    @PutMapping("/{id}/end")
    public FeeExemptionResponse end(
            @PathVariable UUID id, @Valid @RequestBody EndFeeExemptionRequest request, Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return FeeExemptionWebMapper.toResponse(endFeeExemption.execute(
                FeeExemptionWebMapper.toCommand(groupId, new ExemptionId(id), request, authentication.getName())));
    }

    @GetMapping
    public List<FeeExemptionResponse> list(@RequestParam(name = "memberId", required = false) UUID memberId) {
        return listFeeExemptions.execute(TenantContext.require(), memberId).stream()
                .map(FeeExemptionWebMapper::toResponse)
                .toList();
    }
}
