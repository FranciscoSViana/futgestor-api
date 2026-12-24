package com.futgestorapi.member.application.port.out;

import com.futgestorapi.member.domain.model.CollectionConsent;
import com.futgestorapi.member.domain.model.MemberId;

import java.util.Optional;

public interface LoadCollectionConsentPort {

    /**
     * Vazio significa que o membro nunca registrou autorização (equivale a "não autorizou").
     */
    Optional<CollectionConsent> findByMember(MemberId memberId);
}
