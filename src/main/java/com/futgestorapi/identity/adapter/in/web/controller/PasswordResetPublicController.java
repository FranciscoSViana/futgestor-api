package com.futgestorapi.identity.adapter.in.web.controller;

import com.futgestorapi.identity.adapter.in.web.dto.request.ConfirmPasswordResetRequest;
import com.futgestorapi.identity.adapter.in.web.dto.request.RequestPasswordResetRequest;
import com.futgestorapi.identity.adapter.in.web.mapper.PasswordResetWebMapper;
import com.futgestorapi.identity.application.port.in.ConfirmPasswordResetUseCase;
import com.futgestorapi.identity.application.port.in.RequestPasswordResetUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/password-reset")
public class PasswordResetPublicController {

    private final RequestPasswordResetUseCase requestPasswordResetUseCase;
    private final ConfirmPasswordResetUseCase confirmPasswordResetUseCase;

    public PasswordResetPublicController(
            RequestPasswordResetUseCase requestPasswordResetUseCase,
            ConfirmPasswordResetUseCase confirmPasswordResetUseCase) {
        this.requestPasswordResetUseCase = requestPasswordResetUseCase;
        this.confirmPasswordResetUseCase = confirmPasswordResetUseCase;
    }

    /**
     * "Esqueci minha senha". Responde 202 sem corpo, sempre igual: não revela se o e-mail tem conta.
     */
    @PostMapping("/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void request(@Valid @RequestBody RequestPasswordResetRequest request) {
        requestPasswordResetUseCase.execute(PasswordResetWebMapper.toCommand(request));
    }

    /**
     * Define a nova senha com o link recebido. 204 sem corpo; o login é um passo separado.
     */
    @PostMapping("/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@Valid @RequestBody ConfirmPasswordResetRequest request) {
        confirmPasswordResetUseCase.execute(PasswordResetWebMapper.toCommand(request));
    }
}
