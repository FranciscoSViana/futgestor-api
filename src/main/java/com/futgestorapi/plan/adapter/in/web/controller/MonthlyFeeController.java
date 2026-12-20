package com.futgestorapi.plan.adapter.in.web.controller;

import com.futgestorapi.plan.adapter.in.web.dto.request.SetMonthlyFeeRequest;
import com.futgestorapi.plan.adapter.in.web.dto.response.MonthlyFeeResponse;
import com.futgestorapi.plan.adapter.in.web.mapper.MonthlyFeeWebMapper;
import com.futgestorapi.plan.application.port.in.GetMonthlyFeeUseCase;
import com.futgestorapi.plan.application.port.in.SetMonthlyFeeUseCase;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Mensalidade do grupo: define a primeira ou reajusta (vale dali para frente). Escrever exige gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/monthly-fee")
public class MonthlyFeeController {

    private final GetMonthlyFeeUseCase getMonthlyFee;
    private final SetMonthlyFeeUseCase setMonthlyFee;

    public MonthlyFeeController(GetMonthlyFeeUseCase getMonthlyFee, SetMonthlyFeeUseCase setMonthlyFee) {
        this.getMonthlyFee = getMonthlyFee;
        this.setMonthlyFee = setMonthlyFee;
    }

    @GetMapping
    public MonthlyFeeResponse get() {
        return MonthlyFeeWebMapper.toResponse(getMonthlyFee.execute(TenantContext.require()));
    }

    @PutMapping
    public MonthlyFeeResponse set(@Valid @RequestBody SetMonthlyFeeRequest request, Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return MonthlyFeeWebMapper.toResponse(setMonthlyFee.execute(
                MonthlyFeeWebMapper.toCommand(groupId, request, authentication.getName())));
    }
}
