package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;

/**
 * Pergunta que outros módulos podem fazer sem conhecer o módulo de identidade:
 * "esta pessoa é gestora ativa deste grupo?".
 */
public interface ManagerAccess {

    /**
     * Não retorna nada quando é gestora ativa; caso contrário lança a exceção de acesso negado (403).
     */
    void requireManager(String username, GroupId groupId);

    /**
     * Mesma pergunta, sem exceção: serve para decidir o que mostrar (por exemplo, dados privados).
     */
    boolean isManager(String username, GroupId groupId); // NOVO
}
