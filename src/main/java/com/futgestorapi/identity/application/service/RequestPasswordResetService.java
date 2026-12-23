package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.RequestPasswordResetCommand;
import com.futgestorapi.identity.application.port.in.RequestPasswordResetUseCase;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.application.port.out.RecoveryThrottlePort;
import com.futgestorapi.identity.domain.model.RecoveryChannel;
import com.futgestorapi.identity.domain.model.UserAccount;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RequestPasswordResetService implements RequestPasswordResetUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(RequestPasswordResetService.class);

    private final LoadUserPort loadUserPort;
    private final RecoveryLinkService recoveryLinkService;
    private final RecoveryThrottlePort recoveryThrottlePort;

    public RequestPasswordResetService(
            LoadUserPort loadUserPort,
            RecoveryLinkService recoveryLinkService,
            RecoveryThrottlePort recoveryThrottlePort) {
        this.loadUserPort = loadUserPort;
        this.recoveryLinkService = recoveryLinkService;
        this.recoveryThrottlePort = recoveryThrottlePort;
    }

    /**
     * Quem chama recebe sempre a mesma resposta, exista a conta ou não, passe do limite ou não, funcione
     * o envio ou não. Por isso nada aqui lança exceção por causa do e-mail informado.
     */
    @Override
    public void execute(RequestPasswordResetCommand command) {
        if (!recoveryThrottlePort.tryAcquire(command.email())) {
            LOG.info("Pedido de recuperação ignorado: limite de pedidos atingido");
            return;
        }
        RecoveryChannel channel = command.channel();
        if (channel == RecoveryChannel.MANUAL || !recoveryLinkService.isAvailable(channel)) {
            LOG.warn("Pedido de recuperação ignorado: canal {} indisponível", channel);
            return;
        }
        loadUserPort.findByEmail(command.email())
                .filter(UserAccount::canLogin)
                .ifPresent(user -> recoveryLinkService.issue(user, channel, null));
    }
}
