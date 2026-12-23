package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.out.RecoveryDeliveryPort;
import com.futgestorapi.identity.application.port.out.SavePasswordResetTokenPort;
import com.futgestorapi.identity.application.port.out.TokenGeneratorPort;
import com.futgestorapi.identity.application.result.PasswordResetIssuedResult;
import com.futgestorapi.identity.domain.exception.RecoveryChannelUnavailableException;
import com.futgestorapi.identity.domain.model.PasswordResetToken;
import com.futgestorapi.identity.domain.model.RecoveryChannel;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.domain.model.UserId;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Peça comum dos dois pedidos (da pessoa e do gestor): emite o link, substitui os anteriores e entrega pelo canal.
 * O token só existe aqui, em memória, e no link entregue; no banco vai apenas o hash.
 */
@Service
@Transactional
public class RecoveryLinkService {

    private static final Logger LOG = LoggerFactory.getLogger(RecoveryLinkService.class);

    private final SavePasswordResetTokenPort savePasswordResetTokenPort;
    private final TokenGeneratorPort tokenGeneratorPort;
    private final List<RecoveryDeliveryPort> deliveries;
    private final Clock clock;
    private final Duration validity;
    private final String webBaseUrl;

    /**
     * Construtor do Spring. Os canais vêm de um ObjectProvider porque pode não haver nenhum ligado (produção sem o
     * perfil "email"): nesse caso só o canal MANUAL funciona e o app sobe normalmente.
     */
    @Autowired
    public RecoveryLinkService(
            SavePasswordResetTokenPort savePasswordResetTokenPort,
            TokenGeneratorPort tokenGeneratorPort,
            ObjectProvider<RecoveryDeliveryPort> deliveries,
            Clock clock,
            @Value("${futgestor.recovery.validity:30m}") Duration validity,
            @Value("${futgestor.recovery.web-base-url:${FUTGESTOR_WEB_BASE_URL:http://localhost:4200}}") String webBaseUrl) {
        this(savePasswordResetTokenPort, tokenGeneratorPort, deliveries.orderedStream().toList(), clock, validity, webBaseUrl);
    }

    public RecoveryLinkService(
            SavePasswordResetTokenPort savePasswordResetTokenPort,
            TokenGeneratorPort tokenGeneratorPort,
            List<RecoveryDeliveryPort> deliveries,
            Clock clock,
            Duration validity,
            String webBaseUrl) {
        this.savePasswordResetTokenPort = savePasswordResetTokenPort;
        this.tokenGeneratorPort = tokenGeneratorPort;
        this.deliveries = deliveries;
        this.clock = clock;
        this.validity = validity;
        this.webBaseUrl = webBaseUrl.endsWith("/") ? webBaseUrl.substring(0, webBaseUrl.length() - 1) : webBaseUrl;
    }

    /**
     * MANUAL está sempre disponível; os demais dependem de haver um adaptador ligado.
     */
    public boolean isAvailable(RecoveryChannel channel) {
        return channel == RecoveryChannel.MANUAL || findDelivery(channel).isPresent();
    }

    public PasswordResetIssuedResult issue(UserAccount user, RecoveryChannel channel, UserId requestedBy) {
        if (!isAvailable(channel)) {
            throw new RecoveryChannelUnavailableException();
        }
        Instant now = clock.instant();
        savePasswordResetTokenPort.invalidatePendingOf(user.id(), now);

        String token = tokenGeneratorPort.newToken();
        PasswordResetToken saved = savePasswordResetTokenPort.save(PasswordResetToken.issue(
                UUID.randomUUID(), user.id(), tokenGeneratorPort.hash(token), channel, requestedBy, now, validity));

        boolean delivered = channel != RecoveryChannel.MANUAL && deliver(user, channel, token, saved.expiresAt());
        return new PasswordResetIssuedResult(channel, delivered, token, saved.expiresAt());
    }

    private boolean deliver(UserAccount user, RecoveryChannel channel, String token, Instant expiresAt) {
        RecoveryDeliveryPort delivery = findDelivery(channel).orElseThrow(RecoveryChannelUnavailableException::new);
        try {
            delivery.deliver(user.id(), user.email(), user.fullName(), webBaseUrl + "/redefinir-senha?token=" + token, expiresAt);
            return true;
        } catch (RuntimeException exception) {
            // Sem a mensagem da exceção: ela pode carregar e-mail, telefone ou o próprio link.
            LOG.warn("Falha ao entregar link de recuperação pelo canal {} ({})", channel, exception.getClass().getSimpleName());
            return false;
        }
    }

    private Optional<RecoveryDeliveryPort> findDelivery(RecoveryChannel channel) {
        return deliveries.stream().filter(delivery -> delivery.channel() == channel).findFirst();
    }
}
