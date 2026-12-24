package com.futgestorapi.identity.adapter.in.web.controller;

import com.futgestorapi.identity.adapter.in.web.dto.response.PurgedTokensResponse;
import com.futgestorapi.identity.application.port.in.PurgeExpiredSignupsUseCase;
import com.futgestorapi.shared.config.SchedulerSecretVerifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Manutenção chamada pelo agendador, com o mesmo segredo dos outros endpoints internos.
 */
@RestController
@RequestMapping("/api/v1/internal/signups")
public class InternalSignupController {

    static final String SECRET_HEADER = "X-Scheduler-Secret";

    private final SchedulerSecretVerifier secretVerifier;
    private final PurgeExpiredSignupsUseCase purgeExpiredSignups;

    public InternalSignupController(
            SchedulerSecretVerifier secretVerifier, PurgeExpiredSignupsUseCase purgeExpiredSignups) {
        this.secretVerifier = secretVerifier;
        this.purgeExpiredSignups = purgeExpiredSignups;
    }

    @PostMapping("/purge")
    public ResponseEntity<PurgedTokensResponse> purge(
            @RequestHeader(value = SECRET_HEADER, required = false) String secret) {
        if (!secretVerifier.isValid(secret)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(new PurgedTokensResponse(purgeExpiredSignups.execute()));
    }
}
