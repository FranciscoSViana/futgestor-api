package com.futgestorapi.billing.adapter.in.web.controller;

import com.futgestorapi.billing.adapter.in.web.dto.request.UpdateNotificationSettingsRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.CollectionMessagesResponse;
import com.futgestorapi.billing.adapter.in.web.dto.response.NotificationSettingsResponse;
import com.futgestorapi.billing.adapter.in.web.mapper.BillingNotificationWebMapper;
import com.futgestorapi.billing.application.command.GetNotificationSettingsCommand;
import com.futgestorapi.billing.application.port.in.BuildCollectionMessagesUseCase;
import com.futgestorapi.billing.application.port.in.GetNotificationSettingsUseCase;
import com.futgestorapi.billing.application.port.in.UpdateNotificationSettingsUseCase;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Lembretes de cobrança: configuração do grupo e geração dos textos para o gestor enviar. Só para gestor.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/billing/notifications")
public class BillingNotificationController {

    private final GetNotificationSettingsUseCase getSettings;
    private final UpdateNotificationSettingsUseCase updateSettings;
    private final BuildCollectionMessagesUseCase buildMessages;

    public BillingNotificationController(
            GetNotificationSettingsUseCase getSettings, UpdateNotificationSettingsUseCase updateSettings,
            BuildCollectionMessagesUseCase buildMessages) {
        this.getSettings = getSettings;
        this.updateSettings = updateSettings;
        this.buildMessages = buildMessages;
    }

    @GetMapping("/settings")
    public NotificationSettingsResponse settings(Authentication authentication) {
        return BillingNotificationWebMapper.toResponse(getSettings.execute(
                new GetNotificationSettingsCommand(TenantContext.require(), authentication.getName())));
    }

    @PutMapping("/settings")
    public NotificationSettingsResponse update(
            @Valid @RequestBody UpdateNotificationSettingsRequest request, Authentication authentication) {
        return BillingNotificationWebMapper.toResponse(updateSettings.execute(
                BillingNotificationWebMapper.toUpdateCommand(
                        TenantContext.require(), request, authentication.getName())));
    }

    /**
     * Gera os textos de cobrança, sem enviar nada. {@code scope}: GROUP, INDIVIDUAL ou ALL. {@code offsets}: dias
     * separados por vírgula (ex.: 0,5). {@code allOverdue=true}: todos os atrasados.
     */
    @GetMapping("/messages")
    public CollectionMessagesResponse messages(
            @RequestParam(name = "scope", required = false) String scope,
            @RequestParam(name = "asOf", required = false) String asOf,
            @RequestParam(name = "offsets", required = false) String offsets,
            @RequestParam(name = "allOverdue", defaultValue = "false") boolean allOverdue,
            Authentication authentication) {
        return BillingNotificationWebMapper.toResponse(buildMessages.execute(
                BillingNotificationWebMapper.toMessagesCommand(
                        TenantContext.require(), scope, asOf, offsets, allOverdue, authentication.getName())));
    }
}
