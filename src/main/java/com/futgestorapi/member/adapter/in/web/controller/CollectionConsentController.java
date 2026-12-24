package com.futgestorapi.member.adapter.in.web.controller;

import com.futgestorapi.member.adapter.in.web.dto.request.SetCollectionConsentRequest;
import com.futgestorapi.member.adapter.in.web.dto.response.CollectionConsentResponse;
import com.futgestorapi.member.adapter.in.web.mapper.CollectionConsentWebMapper;
import com.futgestorapi.member.application.command.ListCollectionConsentsCommand;
import com.futgestorapi.member.application.port.in.ListCollectionConsentsUseCase;
import com.futgestorapi.member.application.port.in.SetCollectionConsentUseCase;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Autorização de cobrança pelo WhatsApp (LGPD). Só para gestor; a conferência fica nos casos de uso.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/members")
public class CollectionConsentController {

    private final SetCollectionConsentUseCase setConsent;
    private final ListCollectionConsentsUseCase listConsents;

    public CollectionConsentController(SetCollectionConsentUseCase setConsent, ListCollectionConsentsUseCase listConsents) {
        this.setConsent = setConsent;
        this.listConsents = listConsents;
    }

    @GetMapping("/collection-consents")
    public List<CollectionConsentResponse> list(Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return listConsents.execute(new ListCollectionConsentsCommand(groupId, authentication.getName())).stream()
                .map(CollectionConsentWebMapper::toResponse)
                .toList();
    }

    @PutMapping("/{memberId}/collection-consent")
    public CollectionConsentResponse set(
            @PathVariable UUID memberId, @Valid @RequestBody SetCollectionConsentRequest request,
            Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return CollectionConsentWebMapper.toResponse(setConsent.execute(
                CollectionConsentWebMapper.toCommand(request, groupId, memberId, authentication.getName())));
    }
}
