package com.futgestorapi.identity.application.port.in;

import com.futgestorapi.identity.application.command.RequestPasswordResetCommand;

public interface RequestPasswordResetUseCase {

    /**
     * Pedido da própria pessoa. Nunca revela se o e-mail existe: não devolve nada e não lança por e-mail desconhecido.
     */
    void execute(RequestPasswordResetCommand command);
}
