package com.futgestorapi.billing.adapter.in.web.controller;

import com.futgestorapi.billing.adapter.in.web.dto.response.AuditTrailResponse;
import com.futgestorapi.billing.adapter.in.web.mapper.BillingAuditWebMapper;
import com.futgestorapi.billing.application.port.in.GetAuditTrailUseCase;
import com.futgestorapi.shared.tenant.TenantContext;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Trilha de auditoria do billing. Só leitura, só para gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/billing/audit")
public class BillingAuditController {

    private final GetAuditTrailUseCase getAuditTrail;

    public BillingAuditController(GetAuditTrailUseCase getAuditTrail) {
        this.getAuditTrail = getAuditTrail;
    }

    @GetMapping
    public AuditTrailResponse trail(
            @RequestParam(name = "from", required = false) String from,
            @RequestParam(name = "to", required = false) String to,
            @RequestParam(name = "action", required = false) String action,
            Authentication authentication) {
        return BillingAuditWebMapper.toResponse(getAuditTrail.execute(
                BillingAuditWebMapper.toCommand(TenantContext.require(), from, to, action, authentication.getName())));
    }
}
