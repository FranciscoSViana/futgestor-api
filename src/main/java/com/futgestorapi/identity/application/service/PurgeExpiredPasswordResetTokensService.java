package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.in.PurgeExpiredPasswordResetTokensUseCase;
import com.futgestorapi.identity.application.port.out.PurgePasswordResetTokensPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;

/**
 * Limpeza de manutenção: guarda os links vencidos por alguns dias (para investigar um suporte) e depois apaga.
 * Só apaga linhas de {@code password_reset_token}; nada de ledger, cobrança ou conta.
 */
@Service
@Transactional
public class PurgeExpiredPasswordResetTokensService implements PurgeExpiredPasswordResetTokensUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(PurgeExpiredPasswordResetTokensService.class);

    private final PurgePasswordResetTokensPort purgePort;
    private final Clock clock;
    private final Duration retention;

    public PurgeExpiredPasswordResetTokensService(
            PurgePasswordResetTokensPort purgePort,
            Clock clock,
            @Value("${futgestor.recovery.retention:7d}") Duration retention) {
        if (retention.isNegative()) {
            throw new IllegalArgumentException("A retenção não pode ser negativa.");
        }
        this.purgePort = purgePort;
        this.clock = clock;
        this.retention = retention;
    }

    @Override
    public int execute() {
        int deleted = purgePort.deleteExpiredBefore(clock.instant().minus(retention));
        LOG.info("Links de redefinição vencidos apagados: {}", deleted);
        return deleted;
    }
}
