package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.RequestSignupCommand;
import com.futgestorapi.identity.application.port.in.RequestSignupUseCase;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.application.port.out.PasswordHasherPort;
import com.futgestorapi.identity.application.port.out.SavePendingSignupPort;
import com.futgestorapi.identity.application.port.out.SignupMailPort;
import com.futgestorapi.identity.application.port.out.SignupThrottlePort;
import com.futgestorapi.identity.application.port.out.TokenGeneratorPort;
import com.futgestorapi.identity.domain.exception.SignupRateLimitedException;
import com.futgestorapi.identity.domain.exception.SignupTermsNotAcceptedException;
import com.futgestorapi.identity.domain.model.PasswordPolicy;
import com.futgestorapi.identity.domain.model.PendingSignup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@Transactional
public class RequestSignupService implements RequestSignupUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(RequestSignupService.class);

    private final LoadUserPort loadUserPort;
    private final SavePendingSignupPort savePendingSignupPort;
    private final PasswordHasherPort passwordHasherPort;
    private final TokenGeneratorPort tokenGeneratorPort;
    private final SignupThrottlePort throttlePort;
    private final SignupMailPort mailPort; // nulo quando nenhum canal de e-mail está ligado
    private final Clock clock;
    private final Duration validity;
    private final String termsVersion;
    private final String webBaseUrl;
    private final String loginPath;

    /**
     * Construtor do Spring. O e-mail vem de um ObjectProvider porque pode não haver adaptador (produção sem o perfil
     * "email"): o app sobe, o cadastro não envia nada e isso aparece no log.
     */
    @Autowired
    public RequestSignupService(
            LoadUserPort loadUserPort,
            SavePendingSignupPort savePendingSignupPort,
            PasswordHasherPort passwordHasherPort,
            TokenGeneratorPort tokenGeneratorPort,
            SignupThrottlePort throttlePort,
            ObjectProvider<SignupMailPort> mailPort,
            Clock clock,
            @Value("${futgestor.signup.validity:24h}") Duration validity,
            @Value("${futgestor.signup.terms-version:2026-12}") String termsVersion,
            @Value("${futgestor.recovery.web-base-url:${FUTGESTOR_WEB_BASE_URL:http://localhost:4200}}") String webBaseUrl,
            @Value("${futgestor.signup.login-path:/login}") String loginPath) {
        this(loadUserPort, savePendingSignupPort, passwordHasherPort, tokenGeneratorPort, throttlePort,
                mailPort.getIfAvailable(), clock, validity, termsVersion, webBaseUrl, loginPath);
    }

    public RequestSignupService(
            LoadUserPort loadUserPort,
            SavePendingSignupPort savePendingSignupPort,
            PasswordHasherPort passwordHasherPort,
            TokenGeneratorPort tokenGeneratorPort,
            SignupThrottlePort throttlePort,
            SignupMailPort mailPort,
            Clock clock,
            Duration validity,
            String termsVersion,
            String webBaseUrl,
            String loginPath) {
        this.loadUserPort = loadUserPort;
        this.savePendingSignupPort = savePendingSignupPort;
        this.passwordHasherPort = passwordHasherPort;
        this.tokenGeneratorPort = tokenGeneratorPort;
        this.throttlePort = throttlePort;
        this.mailPort = mailPort;
        this.clock = clock;
        this.validity = validity;
        this.termsVersion = termsVersion;
        this.webBaseUrl = webBaseUrl.endsWith("/") ? webBaseUrl.substring(0, webBaseUrl.length() - 1) : webBaseUrl;
        this.loginPath = loginPath;
    }

    @Override
    public void execute(RequestSignupCommand command) {
        if (!command.acceptedTerms()) {
            throw new SignupTermsNotAcceptedException();
        }
        PasswordPolicy.validate(command.password());

        String ipHash = tokenGeneratorPort.hash("ip:" + command.clientIp());
        if (!throttlePort.tryAcquireIp(ipHash)) {
            LOG.info("Cadastro recusado: limite por IP atingido");
            throw new SignupRateLimitedException();
        }
        if (!throttlePort.tryAcquireEmail(command.email())) {
            // Mesma resposta de sucesso: quem está sendo "spamado" não pode ser descoberto por quem testa o formulário.
            LOG.info("Cadastro ignorado: limite por e-mail atingido");
            return;
        }
        if (mailPort == null) {
            LOG.warn("Cadastro ignorado: nenhum canal de e-mail ligado (use o perfil 'email')");
            return;
        }

        if (loadUserPort.findByEmail(command.email()).isPresent()) {
            send("aviso de conta existente", () -> mailPort.sendAlreadyRegistered(
                    command.email(), command.fullName(), webBaseUrl + loginPath));
            return;
        }

        Instant now = clock.instant();
        savePendingSignupPort.deleteUnconfirmedOf(command.email());
        String token = tokenGeneratorPort.newToken();
        PendingSignup saved = savePendingSignupPort.save(PendingSignup.create(
                UUID.randomUUID(), command.email(), command.fullName(), passwordHasherPort.hash(command.password()),
                command.groupName(), tokenGeneratorPort.hash(token), termsVersion, ipHash, now, validity));

        String link = webBaseUrl + "/cadastro/confirmar?token=" + token;
        send("confirmação", () -> mailPort.sendConfirmation(command.email(), command.fullName(), link, saved.expiresAt()));
    }

    private void send(String what, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException exception) {
            // Sem a mensagem da exceção: ela pode carregar e-mail ou o link.
            LOG.warn("Falha ao enviar e-mail de {} ({})", what, exception.getClass().getSimpleName());
        }
    }
}
