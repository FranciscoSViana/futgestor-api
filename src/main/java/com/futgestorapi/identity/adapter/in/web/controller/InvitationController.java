package com.futgestorapi.identity.adapter.in.web.controller;

import com.futgestorapi.identity.adapter.in.web.dto.request.InviteUserRequest;
import com.futgestorapi.identity.adapter.in.web.dto.response.InvitationIssuedResponse;
import com.futgestorapi.identity.adapter.in.web.mapper.InvitationWebMapper;
import com.futgestorapi.identity.application.port.in.GetCurrentUserUseCase;
import com.futgestorapi.identity.application.port.in.InviteUserUseCase;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/g/{slug}/invitations")
public class InvitationController {

    private final InviteUserUseCase inviteUserUseCase;
    private final GetCurrentUserUseCase getCurrentUserUseCase;

    public InvitationController(InviteUserUseCase inviteUserUseCase, GetCurrentUserUseCase getCurrentUserUseCase) {
        this.inviteUserUseCase = inviteUserUseCase;
        this.getCurrentUserUseCase = getCurrentUserUseCase;
    }

    /**
     * Grupo = TenantContext (preenchido pelo filtro a partir do vínculo). Quem convida = sessão.
     * O papel de gestor é conferido no InviteUserService e vira 403 pelo GlobalExceptionHandler.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InvitationIssuedResponse invite(
            @Valid @RequestBody InviteUserRequest request, Authentication authentication) {
        GroupId groupId = TenantContext.require();
        UserId inviter = getCurrentUserUseCase.execute(new Email(authentication.getName())).userId();
        return InvitationWebMapper.toResponse(
                inviteUserUseCase.execute(InvitationWebMapper.toCommand(request, groupId, inviter)));
    }
}
