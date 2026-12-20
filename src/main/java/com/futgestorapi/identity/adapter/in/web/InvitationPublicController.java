package com.futgestorapi.identity.adapter.in.web.controller;

import com.futgestorapi.identity.adapter.in.web.dto.request.AcceptInvitationRequest;
import com.futgestorapi.identity.adapter.in.web.mapper.InvitationWebMapper;
import com.futgestorapi.identity.application.port.in.AcceptInvitationUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/public/invitations")
public class InvitationPublicController {

    private final AcceptInvitationUseCase acceptInvitationUseCase;

    public InvitationPublicController(AcceptInvitationUseCase acceptInvitationUseCase) {
        this.acceptInvitationUseCase = acceptInvitationUseCase;
    }

    /**
     * Define a senha e ativa a conta. Responde 204 sem corpo: o login é um passo separado.
     */
    @PostMapping("/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void accept(@Valid @RequestBody AcceptInvitationRequest request) {
        acceptInvitationUseCase.execute(InvitationWebMapper.toCommand(request));
    }
}
