package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.shared.domain.model.GroupId;

public interface GroupManagersPort {

    /**
     * Trava os vínculos ativos de gestor do grupo até o fim da transação e devolve quantos são. A trava impede que
     * dois gestores se rebaixem ao mesmo tempo e deixem o grupo sem ninguém.
     */
    int lockAndCountActiveManagers(GroupId groupId);
}
