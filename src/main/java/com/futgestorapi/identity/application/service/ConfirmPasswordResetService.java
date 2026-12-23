package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.ConfirmPasswordResetCommand;
import com.futgestorapi.identity.application.port.in.ConfirmPasswordResetUseCase;
import com.futgestorapi.identity.application.port.out.*;
import com.futgestorapi.identity.domain.exception.PasswordResetLinkInvalidException;
import com.futgestorapi.identity.domain.model.PasswordPolicy;
import com.futgestorapi.identity.domain.model.PasswordResetToken;
import com.futgestorapi.identity.domain.model.UserAccount;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@Transactional
public class ConfirmPasswordResetService implements ConfirmPasswordResetUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(ConfirmPasswordResetService.class);

    private final LoadPasswordResetTokenPort loadPasswordResetTokenPort;
    private final SavePasswordResetTokenPort savePasswordResetTokenPort;
    private final LoadUserByIdPort loadUserByIdPort;
    private final SaveUserPort saveUserPort;
    private final PasswordHasherPort passwordHasherPort;
    private final TokenGeneratorPort tokenGeneratorPort;
    private final SessionTerminatorPort sessionTerminatorPort;
    private final LoginThrottlePort loginThrottlePort;
    private final Clock clock;

    public ConfirmPasswordResetService(
            LoadPasswordResetTokenPort loadPasswordResetTokenPort,
            SavePasswordResetTokenPort savePasswordResetTokenPort,
            LoadUserByIdPort loadUserByIdPort,
            SaveUserPort saveUserPort,
            PasswordHasherPort passwordHasherPort,
            TokenGeneratorPort tokenGeneratorPort,
            SessionTerminatorPort sessionTerminatorPort,
            LoginThrottlePort loginThrottlePort,
            Clock clock) {
        this.loadPasswordResetTokenPort = loadPasswordResetTokenPort;
        this.savePasswordResetTokenPort = savePasswordResetTokenPort;
        this.loadUserByIdPort = loadUserByIdPort;
        this.saveUserPort = saveUserPort;
        this.passwordHasherPort = passwordHasherPort;
        this.tokenGeneratorPort = tokenGeneratorPort;
        this.sessionTerminatorPort = sessionTerminatorPort;
        this.loginThrottlePort = loginThrottlePort;
        this.clock = clock;
    }

    @Override
    public void execute(ConfirmPasswordResetCommand command) {
        PasswordPolicy.validate(command.rawPassword());

        Instant now = clock.instant();
        PasswordResetToken token = loadPasswordResetTokenPort
                .findByTokenHash(tokenGeneratorPort.hash(command.token()))
                .orElseThrow(PasswordResetLinkInvalidException::new);
        PasswordResetToken consumed = token.consume(now);

        UserAccount user = loadUserByIdPort.findById(token.userId())
                .filter(UserAccount::canLogin)
                .orElseThrow(PasswordResetLinkInvalidException::new);

        saveUserPort.save(user.withPassword(passwordHasherPort.hash(command.rawPassword())));
        savePasswordResetTokenPort.save(consumed);
        savePasswordResetTokenPort.invalidatePendingOf(user.id(), now);

        // Quem tinha a senha antiga (ou o aparelho perdido) perde o acesso; e o bloqueio por tentativas cai.
        sessionTerminatorPort.terminateAllOf(user.email());
        loginThrottlePort.reset(user.email());
        LOG.info("Senha redefinida: conta={}", user.id());
    }
}
