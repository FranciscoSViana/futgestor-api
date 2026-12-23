package com.futgestorapi.identity.adapter.in.web.controller;

import com.futgestorapi.identity.adapter.in.web.dto.request.IssuePasswordResetRequest;
import com.futgestorapi.identity.adapter.in.web.dto.response.PasswordResetIssuedResponse;
import com.futgestorapi.identity.adapter.in.web.mapper.PasswordResetWebMapper;
import com.futgestorapi.identity.application.port.in.IssuePasswordResetUseCase;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/g/{slug}/members/{memberId}/password-reset")
public class MemberPasswordResetController {

    private final IssuePasswordResetUseCase issuePasswordResetUseCase;

    public MemberPasswordResetController(IssuePasswordResetUseCase issuePasswordResetUseCase) {
        this.issuePasswordResetUseCase = issuePasswordResetUseCase;
    }

    /**
     * O gestor gera um novo link para o membro. A conferência de que quem pede é gestor do grupo fica no caso de uso
     * (vira 403 pelo GlobalExceptionHandler).
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PasswordResetIssuedResponse issue(
            @PathVariable UUID memberId,
            @Valid @RequestBody(required = false) IssuePasswordResetRequest request,
            Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return PasswordResetWebMapper.toResponse(issuePasswordResetUseCase.execute(
                PasswordResetWebMapper.toCommand(request, groupId, authentication.getName(), memberId)));
    }
}
