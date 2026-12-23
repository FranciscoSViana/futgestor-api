package com.futgestorapi.billing.adapter.in.web.controller;

import com.futgestorapi.billing.adapter.in.web.dto.request.RecordPaymentRequest;
import com.futgestorapi.billing.adapter.in.web.dto.request.ReverseLedgerEntryRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.CancelChargeResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.MemberStatementResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.RecordPaymentResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.ReverseLedgerEntryResponse;
import com.futgestorapi.billing.adapter.in.web.mapper.LedgerWebMapper;
import com.futgestorapi.billing.application.port.in.*;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Pagamentos, estornos, cancelamento de cobrança e extrato do membro. Tudo é só para gestor,
 * exceto {@code GET /me/statement}, em que o membro lê o próprio extrato.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/billing")
public class LedgerController {

    private final RecordPaymentUseCase recordPayment;
    private final ReverseLedgerEntryUseCase reverseLedgerEntry;
    private final CancelChargeUseCase cancelCharge;
    private final GetMemberStatementUseCase getMemberStatement;
    private final GetMyStatementUseCase getMyStatement; // NOVO

    public LedgerController(
            RecordPaymentUseCase recordPayment,
            ReverseLedgerEntryUseCase reverseLedgerEntry,
            CancelChargeUseCase cancelCharge,
            GetMemberStatementUseCase getMemberStatement,
            GetMyStatementUseCase getMyStatement) { // NOVO
        this.recordPayment = recordPayment;
        this.reverseLedgerEntry = reverseLedgerEntry;
        this.cancelCharge = cancelCharge;
        this.getMemberStatement = getMemberStatement;
        this.getMyStatement = getMyStatement; // NOVO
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

    @GetMapping("/me/statement") // NOVO
    public MemberStatementResponse myStatement(Authentication authentication) { // NOVO
        return LedgerWebMapper.toResponse( // NOVO
                getMyStatement.execute(TenantContext.require(), authentication.getName())); // NOVO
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
