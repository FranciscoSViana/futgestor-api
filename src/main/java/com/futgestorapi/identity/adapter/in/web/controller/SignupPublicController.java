package com.futgestorapi.identity.adapter.in.web.controller;

import com.futgestorapi.identity.adapter.in.web.dto.request.ConfirmSignupRequest;
import com.futgestorapi.identity.adapter.in.web.dto.request.CreateSignupRequest;
import com.futgestorapi.identity.adapter.in.web.dto.response.ConfirmSignupResponse;
import com.futgestorapi.identity.adapter.in.web.mapper.SignupWebMapper;
import com.futgestorapi.identity.application.port.in.ConfirmSignupUseCase;
import com.futgestorapi.identity.application.port.in.RequestSignupUseCase;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/signups")
public class SignupPublicController {

    private final RequestSignupUseCase requestSignupUseCase;
    private final ConfirmSignupUseCase confirmSignupUseCase;

    public SignupPublicController(
            RequestSignupUseCase requestSignupUseCase, ConfirmSignupUseCase confirmSignupUseCase) {
        this.requestSignupUseCase = requestSignupUseCase;
        this.confirmSignupUseCase = confirmSignupUseCase;
    }

    /**
     * Pede o cadastro. 202 sem corpo, sempre igual: não revela se o e-mail já tem conta. O IP vem de getRemoteAddr,
     * já corrigido pelo proxy (server.forward-headers-strategy=framework).
     */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void request(@Valid @RequestBody CreateSignupRequest request, HttpServletRequest httpRequest) {
        requestSignupUseCase.execute(SignupWebMapper.toCommand(request, httpRequest.getRemoteAddr()));
    }

    /**
     * Confirma o e-mail pelo link. Devolve o slug do grupo criado; o login é um passo separado.
     */
    @PostMapping("/confirm")
    public ConfirmSignupResponse confirm(@Valid @RequestBody ConfirmSignupRequest request) {
        return SignupWebMapper.toResponse(confirmSignupUseCase.execute(SignupWebMapper.toCommand(request)));
    }
}
