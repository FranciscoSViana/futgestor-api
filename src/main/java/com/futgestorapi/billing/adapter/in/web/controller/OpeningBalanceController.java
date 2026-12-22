package com.futgestorapi.billing.adapter.in.web.controller;

import com.futgestorapi.billing.adapter.in.web.dto.request.SetOpeningBalanceRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.ImportOpeningBalancesResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.SetOpeningBalanceResponse;
import com.futgestorapi.billing.adapter.in.web.mapper.OpeningBalanceWebMapper;
import com.futgestorapi.billing.application.port.in.GenerateOpeningBalanceTemplateUseCase;
import com.futgestorapi.billing.application.port.in.ImportOpeningBalancesUseCase;
import com.futgestorapi.billing.application.port.in.SetOpeningBalanceUseCase;
import com.futgestorapi.billing.application.result.ImportOpeningBalancesResult;
import com.futgestorapi.billing.application.result.OpeningBalanceTemplateResult;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/**
 * Saldo inicial dos membros na data de corte do grupo: um a um, por CSV, e o modelo de CSV para baixar.
 * Só para gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/billing")
public class OpeningBalanceController {

    private static final MediaType CSV_UTF8 = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final SetOpeningBalanceUseCase setOpeningBalance;
    private final ImportOpeningBalancesUseCase importOpeningBalances;
    private final GenerateOpeningBalanceTemplateUseCase generateTemplate;

    public OpeningBalanceController(
            SetOpeningBalanceUseCase setOpeningBalance, ImportOpeningBalancesUseCase importOpeningBalances,
            GenerateOpeningBalanceTemplateUseCase generateTemplate) {
        this.setOpeningBalance = setOpeningBalance;
        this.importOpeningBalances = importOpeningBalances;
        this.generateTemplate = generateTemplate;
    }

    @PostMapping("/opening-balances")
    @ResponseStatus(HttpStatus.CREATED)
    public SetOpeningBalanceResponse set(
            @Valid @RequestBody SetOpeningBalanceRequest request, Authentication authentication) {
        return OpeningBalanceWebMapper.toResponse(setOpeningBalance.execute(
                OpeningBalanceWebMapper.toCommand(TenantContext.require(), request, authentication.getName())));
    }

    /**
     * Baixa o modelo de CSV com todos os membros do grupo (id e nome), para preencher tipo, valor e observação.
     */
    @GetMapping("/opening-balances/template")
    public ResponseEntity<byte[]> template(Authentication authentication) {
        OpeningBalanceTemplateResult result = generateTemplate.execute(
                OpeningBalanceWebMapper.toTemplateCommand(TenantContext.require(), authentication.getName()));
        return ResponseEntity.ok()
                .contentType(CSV_UTF8)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(result.fileName()).build().toString())
                .body(result.content());
    }

    /**
     * 200 quando o arquivo é válido (gravado só se confirm = true); 422 com a lista de erros por linha quando não é.
     */
    @PostMapping(value = "/opening-balances/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImportOpeningBalancesResponse> importFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("cutoffDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate cutoffDate,
            @RequestParam(name = "confirm", defaultValue = "false") boolean confirm,
            @RequestParam(name = "expectedSha256", required = false) String expectedSha256,
            Authentication authentication) throws IOException {
        ImportOpeningBalancesResult result = importOpeningBalances.execute(OpeningBalanceWebMapper.toImportCommand(
                TenantContext.require(), cutoffDate, file.getBytes(), confirm, expectedSha256,
                authentication.getName()));
        return ResponseEntity.status(result.valid() ? 200 : 422).body(OpeningBalanceWebMapper.toResponse(result));
    }
}
