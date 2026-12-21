package com.futgestorapi.billing.adapter.in.web.controller;

import com.futgestorapi.billing.adapter.in.web.dto.request.CloseBillingMonthRequest;
import com.futgestorapi.billing.adapter.in.web.dto.request.ReopenBillingMonthRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.BillingMonthResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.BillingMonthsResponse;
import com.futgestorapi.billing.adapter.in.web.mapper.BillingMonthWebMapper;
import com.futgestorapi.billing.application.port.in.CloseBillingMonthUseCase;
import com.futgestorapi.billing.application.port.in.ListBillingMonthsUseCase;
import com.futgestorapi.billing.application.port.in.ReopenBillingMonthUseCase;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Fechamento e reabertura dos meses de cobrança. Só para gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/billing/months")
public class BillingMonthController {

    private final CloseBillingMonthUseCase closeBillingMonth;
    private final ReopenBillingMonthUseCase reopenBillingMonth;
    private final ListBillingMonthsUseCase listBillingMonths;

    public BillingMonthController(
            CloseBillingMonthUseCase closeBillingMonth, ReopenBillingMonthUseCase reopenBillingMonth,
            ListBillingMonthsUseCase listBillingMonths) {
        this.closeBillingMonth = closeBillingMonth;
        this.reopenBillingMonth = reopenBillingMonth;
        this.listBillingMonths = listBillingMonths;
    }

    @GetMapping
    public BillingMonthsResponse list(Authentication authentication) {
        return BillingMonthWebMapper.toResponse(listBillingMonths.execute(
                BillingMonthWebMapper.toListCommand(TenantContext.require(), authentication.getName())));
    }

    @PostMapping("/{month}/close")
    public BillingMonthResponse close(
            @PathVariable String month, @Valid @RequestBody(required = false) CloseBillingMonthRequest request,
            Authentication authentication) {
        return BillingMonthWebMapper.toResponse(closeBillingMonth.execute(BillingMonthWebMapper.toCloseCommand(
                TenantContext.require(), month, request, authentication.getName())));
    }

    @PostMapping("/{month}/reopen")
    public BillingMonthResponse reopen(
            @PathVariable String month, @Valid @RequestBody ReopenBillingMonthRequest request,
            Authentication authentication) {
        return BillingMonthWebMapper.toResponse(reopenBillingMonth.execute(BillingMonthWebMapper.toReopenCommand(
                TenantContext.require(), month, request, authentication.getName())));
    }
}
