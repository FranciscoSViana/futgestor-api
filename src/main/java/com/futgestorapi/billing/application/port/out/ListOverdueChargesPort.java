package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;
import java.util.List;

public interface ListOverdueChargesPort {

    /**
     * Cobranças não canceladas com vencimento anterior à data. Quem chama confere o saldo em aberto.
     */
    List<Charge> findDueBefore(GroupId groupId, LocalDate date);
}
