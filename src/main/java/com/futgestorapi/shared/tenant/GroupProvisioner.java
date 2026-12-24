package com.futgestorapi.shared.tenant;

/**
 * Contrato entre módulos: o cadastro (identity) pede um grupo novo ao módulo group sem conhecer a persistência dele.
 */
public interface GroupProvisioner {

    /**
     * Cria um grupo ativo com a paleta padrão e um slug livre derivado do nome (acrescenta -2, -3... se preciso).
     */
    GroupSummary createGroup(String name);
}
