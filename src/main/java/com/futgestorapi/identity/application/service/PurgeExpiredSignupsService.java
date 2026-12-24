package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.in.PurgeExpiredSignupsUseCase;
import com.futgestorapi.identity.application.port.out.PurgePendingSignupsPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;

/**
 * Apaga pedidos de cadastro vencidos (confirmados ou não): eles guardam o hash da senha, então não ficam parados.
 */
@Service
@Transactional
public class PurgeExpiredSignupsService implements PurgeExpiredSignupsUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(PurgeExpiredSignupsService.class);

    private final PurgePendingSignupsPort purgePort;
    private final Clock clock;
    private final Duration retention;

    public PurgeExpiredSignupsService(
            PurgePendingSignupsPort purgePort,
            Clock clock,
            @Value("${futgestor.signup.retention:1d}") Duration retention) {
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
        LOG.info("Pedidos de cadastro vencidos apagados: {}", deleted);
        return deleted;
    }
}
