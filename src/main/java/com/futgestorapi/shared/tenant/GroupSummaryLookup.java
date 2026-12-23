package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Collection;
import java.util.Map;

/**
 * Contrato do núcleo compartilhado: quem implementa é o módulo group; quem usa (ex.: identity, para dizer
 * em quais grupos a pessoa está) não depende do módulo group.
 */
public interface GroupSummaryLookup {

    /**
     * Devolve só os grupos ATIVOS dentre os ids pedidos. Id desconhecido ou de grupo inativo fica de fora.
     */
    Map<GroupId, GroupSummary> findActiveByIds(Collection<GroupId> ids);
}