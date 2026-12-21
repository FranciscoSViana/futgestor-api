package com.futgestorapi.shared.domain.model;

/**
 * Situação do membro vista pela cobrança. Espelha a do cadastro sem criar dependência entre módulos.
 */
public enum BillableMemberStatus {
    ACTIVE,
    ON_LEAVE,
    INACTIVE
}
