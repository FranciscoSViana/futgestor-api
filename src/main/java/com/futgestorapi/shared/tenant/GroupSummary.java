package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;

/**
 * Dados públicos mínimos de um grupo ativo (identificação para telas de seleção de grupo).
 * Não carrega cores, logo nem nada de gestão.
 */
public record GroupSummary(GroupId id, String slug, String name) {
}