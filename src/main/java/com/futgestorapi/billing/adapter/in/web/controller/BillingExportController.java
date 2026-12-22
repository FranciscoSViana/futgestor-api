package com.futgestorapi.billing.adapter.in.web.controller;

import com.futgestorapi.billing.adapter.in.web.mapper.ExportWebMapper;
import com.futgestorapi.billing.application.port.in.ExportMemberStatementUseCase;
import com.futgestorapi.billing.application.port.in.ExportMonthChargesUseCase;
import com.futgestorapi.billing.application.result.ExportFileResult;
import com.futgestorapi.shared.tenant.TenantContext;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Exportação em CSV ou PDF do extrato de um membro e das cobranças de um mês. Só para gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/billing")
public class BillingExportController {

    private final ExportMemberStatementUseCase exportMemberStatement;
    private final ExportMonthChargesUseCase exportMonthCharges;

    public BillingExportController(
            ExportMemberStatementUseCase exportMemberStatement, ExportMonthChargesUseCase exportMonthCharges) {
        this.exportMemberStatement = exportMemberStatement;
        this.exportMonthCharges = exportMonthCharges;
    }

    @GetMapping("/members/{memberId}/statement/export")
    public ResponseEntity<byte[]> exportStatement(
            @PathVariable UUID memberId,
            @RequestParam(name = "format", defaultValue = "csv") String format,
            Authentication authentication) {
        return download(exportMemberStatement.execute(ExportWebMapper.toStatementCommand(
                TenantContext.require(), memberId, format, authentication.getName())));
    }

    @GetMapping("/months/{month}/export")
    public ResponseEntity<byte[]> exportMonth(
            @PathVariable String month,
            @RequestParam(name = "format", defaultValue = "csv") String format,
            Authentication authentication) {
        return download(exportMonthCharges.execute(ExportWebMapper.toMonthCommand(
                TenantContext.require(), month, format, authentication.getName())));
    }

    private static ResponseEntity<byte[]> download(ExportFileResult result) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(result.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(result.fileName()).build().toString())
                .body(result.content());
    }
}
