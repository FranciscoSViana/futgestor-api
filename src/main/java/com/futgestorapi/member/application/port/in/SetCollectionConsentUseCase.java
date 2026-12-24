package com.futgestorapi.member.application.port.in;

import com.futgestorapi.member.application.command.SetCollectionConsentCommand;
import com.futgestorapi.member.application.result.CollectionConsentResult;

public interface SetCollectionConsentUseCase {

    /**
     * Só o gestor registra. Autorizar exige telefone cadastrado; retirar a autorização é sempre permitido.
     */
    CollectionConsentResult execute(SetCollectionConsentCommand command);
}
