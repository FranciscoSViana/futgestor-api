package com.futgestorapi.member.application.port.in;

import com.futgestorapi.member.application.command.ListCollectionConsentsCommand;
import com.futgestorapi.member.application.result.CollectionConsentResult;

import java.util.List;

public interface ListCollectionConsentsUseCase {

    /**
     * Só quem autorizou; quem não aparece na lista não autorizou.
     */
    List<CollectionConsentResult> execute(ListCollectionConsentsCommand command);
}
