package com.futgestorapi.billing.adapter.in.web.controller;

import com.futgestorapi.billing.adapter.in.web.dto.request.SetOpeningBalanceRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.SetOpeningBalanceResponse;
import com.futgestorapi.billing.adapter.in.web.mapper.OpeningBalanceWebMapper;
import com.futgestorapi.billing.application.port.in.SetOpeningBalanceUseCase;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Saldo inicial dos membros na data de corte do grupo. Só para gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/billing")
public class OpeningBalanceController {

    private final SetOpeningBalanceUseCase setOpeningBalance;

    public OpeningBalanceController(SetOpeningBalanceUseCase setOpeningBalance) {
        this.setOpeningBalance = setOpeningBalance;
    }

    @PostMapping("/opening-balances")
    @ResponseStatus(HttpStatus.CREATED)
    public SetOpeningBalanceResponse set(
            @Valid @RequestBody SetOpeningBalanceRequest request, Authentication authentication) {
        return OpeningBalanceWebMapper.toResponse(setOpeningBalance.execute(
                OpeningBalanceWebMapper.toCommand(TenantContext.require(), request, authentication.getName())));
    }
}
