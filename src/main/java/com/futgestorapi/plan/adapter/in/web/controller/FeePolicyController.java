package com.futgestorapi.plan.adapter.in.web.controller;

import com.futgestorapi.plan.adapter.in.web.dto.request.UpdateFeePolicyRequest;
import com.futgestorapi.plan.adapter.in.web.dto.response.FeePolicyResponse;
import com.futgestorapi.plan.adapter.in.web.mapper.FeePolicyWebMapper;
import com.futgestorapi.plan.application.port.in.GetFeePolicyUseCase;
import com.futgestorapi.plan.application.port.in.UpdateFeePolicyUseCase;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Política de cobrança do grupo (goleiro, licença, entrada no meio do mês). Escrever exige gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/fee-policy")
public class FeePolicyController {

    private final GetFeePolicyUseCase getFeePolicy;
    private final UpdateFeePolicyUseCase updateFeePolicy;

    public FeePolicyController(GetFeePolicyUseCase getFeePolicy, UpdateFeePolicyUseCase updateFeePolicy) {
        this.getFeePolicy = getFeePolicy;
        this.updateFeePolicy = updateFeePolicy;
    }

    @GetMapping
    public FeePolicyResponse get() {
        return FeePolicyWebMapper.toResponse(getFeePolicy.execute(TenantContext.require()));
    }

    @PutMapping
    public FeePolicyResponse update(@Valid @RequestBody UpdateFeePolicyRequest request, Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return FeePolicyWebMapper.toResponse(updateFeePolicy.execute(
                FeePolicyWebMapper.toCommand(groupId, request, authentication.getName())));
    }
}
