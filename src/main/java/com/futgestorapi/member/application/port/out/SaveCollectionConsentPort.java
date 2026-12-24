package com.futgestorapi.member.application.port.out;

import com.futgestorapi.member.domain.model.CollectionConsent;

public interface SaveCollectionConsentPort {

    /**
     * Cria ou atualiza o registro do membro.
     */
    CollectionConsent save(CollectionConsent consent);
}
