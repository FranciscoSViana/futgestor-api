package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;

/**
 * Contrato do núcleo compartilhado: quem implementa é o módulo group, quem usa é o módulo identity.
 */
public interface ActiveGroupLookup {

    Optional<GroupId> findActiveGroupId(String slug);
}
