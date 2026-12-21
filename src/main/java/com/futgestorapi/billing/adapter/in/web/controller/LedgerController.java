package com.futgestorapi.billing.adapter.in.web.controller;

import com.futgestorapi.billing.adapter.in.web.dto.request.RecordPaymentRequest;
import com.futgestorapi.billing.adapter.in.web.dto.request.ReverseLedgerEntryRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.CancelChargeResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.MemberStatementResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.RecordPaymentResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.ReverseLedgerEntryResponse;
import com.futgestorapi.billing.adapter.in.web.mapper.LedgerWebMapper;
import com.futgestorapi.billing.application.port.in.CancelChargeUseCase;
import com.futgestorapi.billing.application.port.in.GetMemberStatementUseCase;
import com.futgestorapi.billing.application.port.in.RecordPaymentUseCase;
import com.futgestorapi.billing.application.port.in.ReverseLedgerEntryUseCase;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Pagamentos, estornos, cancelamento de cobrança e extrato do membro. Tudo aqui é só para gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/billing")
public class LedgerController {

    private final RecordPaymentUseCase recordPayment;
    private final ReverseLedgerEntryUseCase reverseLedgerEntry;
    private final CancelChargeUseCase cancelCharge;
    private final GetMemberStatementUseCase getMemberStatement;

    public LedgerController(
            RecordPaymentUseCase recordPayment,
            ReverseLedgerEntryUseCase reverseLedgerEntry,
            CancelChargeUseCase cancelCharge,
            GetMemberStatementUseCase getMemberStatement) {
        this.recordPayment = recordPayment;
        this.reverseLedgerEntry = reverseLedgerEntry;
        this.cancelCharge = cancelCharge;
        this.getMemberStatement = getMemberStatement;
    }

    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public RecordPaymentResponse recordPayment(
            @Valid @RequestBody RecordPaymentRequest request, Authentication authentication) {
        return LedgerWebMapper.toResponse(recordPayment.execute(
                LedgerWebMapper.toCommand(TenantContext.require(), request, authentication.getName())));
    }

    @GetMapping("/members/{memberId}/statement")
    public MemberStatementResponse statement(@PathVariable UUID memberId, Authentication authentication) {
        return LedgerWebMapper.toResponse(getMemberStatement.execute(
                LedgerWebMapper.toStatementCommand(TenantContext.require(), memberId, authentication.getName())));
    }

    @PostMapping("/ledger-entries/{entryId}/reversal")
    @ResponseStatus(HttpStatus.CREATED)
    public ReverseLedgerEntryResponse reverse(
            @PathVariable UUID entryId,
            @Valid @RequestBody(required = false) ReverseLedgerEntryRequest request,
            Authentication authentication) {
        return LedgerWebMapper.toResponse(reverseLedgerEntry.execute(
                LedgerWebMapper.toCommand(TenantContext.require(), entryId, request, authentication.getName())));
    }

    @PostMapping("/charges/{chargeId}/cancel")
    public CancelChargeResponse cancel(@PathVariable UUID chargeId, Authentication authentication) {
        return LedgerWebMapper.toResponse(cancelCharge.execute(
                LedgerWebMapper.toCancelCommand(TenantContext.require(), chargeId, authentication.getName())));
    }
}
