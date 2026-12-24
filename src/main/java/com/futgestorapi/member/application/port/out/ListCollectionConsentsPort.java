package com.futgestorapi.member.application.port.out;

import com.futgestorapi.member.domain.model.CollectionConsent;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;

public interface ListCollectionConsentsPort {

    /**
     * Apenas os membros do grupo com a autorização ligada.
     */
    List<CollectionConsent> findGrantedByGroup(GroupId groupId);
}
