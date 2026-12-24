package com.futgestorapi.identity.application.port.in;

import com.futgestorapi.identity.application.command.RequestSignupCommand;

public interface RequestSignupUseCase {

    /**
     * Registra o pedido e envia o e-mail de confirmação. Para qualquer e-mail válido a resposta é a mesma (não revela
     * se já existe conta). Só lança exceção por senha fraca, termos não aceitos ou limite por IP.
     */
    void execute(RequestSignupCommand command);
}
