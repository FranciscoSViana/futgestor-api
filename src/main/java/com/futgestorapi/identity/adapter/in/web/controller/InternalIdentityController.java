package com.futgestorapi.identity.adapter.in.web.controller;

import com.futgestorapi.identity.adapter.in.web.dto.response.PurgedTokensResponse;
import com.futgestorapi.identity.application.port.in.PurgeExpiredPasswordResetTokensUseCase;
import com.futgestorapi.shared.config.SchedulerSecretVerifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Manutenção chamada pelo agendador (Cloud Scheduler), com o mesmo segredo do billing interno.
 */
@RestController
@RequestMapping("/api/v1/internal/identity")
public class InternalIdentityController {

    static final String SECRET_HEADER = "X-Scheduler-Secret";

    private final SchedulerSecretVerifier secretVerifier;
    private final PurgeExpiredPasswordResetTokensUseCase purgeExpiredTokens;

    public InternalIdentityController(
            SchedulerSecretVerifier secretVerifier, PurgeExpiredPasswordResetTokensUseCase purgeExpiredTokens) {
        this.secretVerifier = secretVerifier;
        this.purgeExpiredTokens = purgeExpiredTokens;
    }

    @PostMapping("/purge-reset-tokens")
    public ResponseEntity<PurgedTokensResponse> purgeResetTokens(
            @RequestHeader(value = SECRET_HEADER, required = false) String secret) {
        if (!secretVerifier.isValid(secret)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(new PurgedTokensResponse(purgeExpiredTokens.execute()));
    }
}
