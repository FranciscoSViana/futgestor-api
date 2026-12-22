package com.futgestorapi.billing.adapter.in.web.controller;

import com.futgestorapi.billing.adapter.in.web.dto.response.CollectionReportResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.DelinquencyReportResponse;
import com.futgestorapi.billing.adapter.in.web.mapper.BillingReportWebMapper;
import com.futgestorapi.billing.application.port.in.ExportDelinquencyReportUseCase;
import com.futgestorapi.billing.application.port.in.GetCollectionReportUseCase;
import com.futgestorapi.billing.application.port.in.GetDelinquencyReportUseCase;
import com.futgestorapi.billing.application.result.ExportFileResult;
import com.futgestorapi.shared.tenant.TenantContext;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Relatórios do gestor: inadimplência e arrecadação. Só leitura, só para gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/billing/reports")
public class BillingReportController {

    private final GetDelinquencyReportUseCase getDelinquency;
    private final ExportDelinquencyReportUseCase exportDelinquency;
    private final GetCollectionReportUseCase getCollection;

    public BillingReportController(
            GetDelinquencyReportUseCase getDelinquency, ExportDelinquencyReportUseCase exportDelinquency,
            GetCollectionReportUseCase getCollection) {
        this.getDelinquency = getDelinquency;
        this.exportDelinquency = exportDelinquency;
        this.getCollection = getCollection;
    }

    @GetMapping("/delinquency")
    public DelinquencyReportResponse delinquency(
            @RequestParam(name = "asOf", required = false) String asOf, Authentication authentication) {
        return BillingReportWebMapper.toResponse(getDelinquency.execute(
                BillingReportWebMapper.toDelinquencyCommand(TenantContext.require(), asOf, authentication.getName())));
    }

    @GetMapping("/delinquency/export")
    public ResponseEntity<byte[]> exportDelinquency(
            @RequestParam(name = "asOf", required = false) String asOf, Authentication authentication) {
        ExportFileResult file = exportDelinquency.execute(
                BillingReportWebMapper.toDelinquencyCommand(TenantContext.require(), asOf, authentication.getName()));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName()).build().toString())
                .body(file.content());
    }

    @GetMapping("/collection")
    public CollectionReportResponse collection(
            @RequestParam("from") String from, @RequestParam("to") String to, Authentication authentication) {
        return BillingReportWebMapper.toResponse(getCollection.execute(
                BillingReportWebMapper.toCollectionCommand(
                        TenantContext.require(), from, to, authentication.getName())));
    }
}
