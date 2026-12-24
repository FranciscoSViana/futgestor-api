package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.UUID;

public interface AnonymizeInvitationsPort {

    /**
     * Troca nome e e-mail dos convites do cadastro por valores genéricos e revoga os pendentes.
     * Devolve quantos convites foram alterados.
     */
    int anonymizeByMember(GroupId groupId, UUID memberId);
}
