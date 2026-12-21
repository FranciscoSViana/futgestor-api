package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;

/**
 * Contrato do núcleo compartilhado: quem implementa é o módulo group, quem usa são rotinas automáticas
 * (ex.: geração mensal de cobranças).
 */
public interface ActiveGroupIdsLookup {

    List<GroupId> findAllActiveGroupIds();
}
