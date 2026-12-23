package com.futgestorapi.billing.adapter.in.web.controller;

import com.futgestorapi.billing.adapter.in.web.dto.request.RegenerateMonthChargesRequest;
import com.futgestorapi.billing.adapter.in.web.dto.request.SetMemberMonthSettingRequest;
import com.futgestorapi.billing.adapter.in.web.dto.request.UpdateBillingSettingsRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.ChargeResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.GenerateMonthChargesResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.RegenerateMonthChargesResponse;
import com.futgestorapi.billing.adapter.in.web.mapper.BillingWebMapper;
import com.futgestorapi.billing.application.port.in.*;
import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Cobranças do grupo. Escrever exige gestor. Ler: o gestor vê todas as cobranças do mês; o membro, só as dele.
 * Os meses trafegam como "AAAA-MM".
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/billing")
public class BillingController {

    private final GenerateMonthChargesUseCase generateMonthCharges;
    private final RegenerateMonthChargesUseCase regenerateMonthCharges;
    private final ListVisibleMonthChargesUseCase listVisibleMonthCharges; // NOVO
    private final SetMemberMonthSettingUseCase setMemberMonthSetting;
    private final UpdateBillingSettingsUseCase updateBillingSettings;

    public BillingController(
            GenerateMonthChargesUseCase generateMonthCharges,
            RegenerateMonthChargesUseCase regenerateMonthCharges,
            ListVisibleMonthChargesUseCase listVisibleMonthCharges, // NOVO
            SetMemberMonthSettingUseCase setMemberMonthSetting,
            UpdateBillingSettingsUseCase updateBillingSettings) {
        this.generateMonthCharges = generateMonthCharges;
        this.regenerateMonthCharges = regenerateMonthCharges;
        this.listVisibleMonthCharges = listVisibleMonthCharges; // NOVO
        this.setMemberMonthSetting = setMemberMonthSetting;
        this.updateBillingSettings = updateBillingSettings;
    }

    @PostMapping("/months/{month}/generate")
    public GenerateMonthChargesResponse generate(@PathVariable String month, Authentication authentication) {
        return BillingWebMapper.toResponse(generateMonthCharges.execute(
                BillingWebMapper.toGenerateCommand(TenantContext.require(), month, authentication.getName())));
    }

    @PostMapping("/months/{month}/regenerate")
    public RegenerateMonthChargesResponse regenerate(
            @PathVariable String month,
            @Valid @RequestBody RegenerateMonthChargesRequest request,
            Authentication authentication) {
        return BillingWebMapper.toResponse(regenerateMonthCharges.execute(BillingWebMapper.toRegenerateCommand(
                TenantContext.require(), month, request, authentication.getName())));
    }

    @GetMapping("/months/{month}/charges")
    public List<ChargeResponse> list(@PathVariable String month, Authentication authentication) { // NOVO
        return listVisibleMonthCharges.execute(
                        TenantContext.require(), YearMonthWebMapper.parse(month), authentication.getName()).stream() // NOVO
                .map(BillingWebMapper::toResponse)
                .toList();
    }

    @PutMapping("/months/{month}/members/{memberId}/setting")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setMemberSetting(
            @PathVariable String month,
            @PathVariable UUID memberId,
            @Valid @RequestBody SetMemberMonthSettingRequest request,
            Authentication authentication) {
        setMemberMonthSetting.execute(BillingWebMapper.toSettingCommand(
                TenantContext.require(), month, memberId, request, authentication.getName()));
    }

    @PutMapping("/settings")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateSettings(
            @Valid @RequestBody UpdateBillingSettingsRequest request, Authentication authentication) {
        updateBillingSettings.execute(
                BillingWebMapper.toSettingsCommand(TenantContext.require(), request, authentication.getName()));
    }
}
