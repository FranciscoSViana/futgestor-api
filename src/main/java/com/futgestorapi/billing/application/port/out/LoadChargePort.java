package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.ChargeId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;

public interface LoadChargePort {

    /**
     * Sempre filtrado pelo grupo: cobrança de outro grupo equivale a inexistente.
     */
    Optional<Charge> findByIdAndGroup(ChargeId id, GroupId groupId);

    /**
     * Igual a {@link #findByIdAndGroup}, mas com trava de escrita até o fim da transação (evita pagamento duplicado).
     */
    Optional<Charge> findByIdAndGroupForUpdate(ChargeId id, GroupId groupId);
}
