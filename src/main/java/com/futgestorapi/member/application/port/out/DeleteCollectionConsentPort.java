package com.futgestorapi.member.application.port.out;

import com.futgestorapi.member.domain.model.MemberId;

public interface DeleteCollectionConsentPort {

    /**
     * Apaga o registro de autorização do membro; sem registro, não faz nada.
     */
    void deleteByMember(MemberId memberId);
}
