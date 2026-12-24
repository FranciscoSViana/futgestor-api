package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.billing.domain.model.LedgerEntryId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;

public interface LoadLedgerEntryPort {

    /**
     * Sempre filtrado pelo grupo: lançamento de outro grupo equivale a inexistente.
     */
    Optional<LedgerEntry> findByIdAndGroup(LedgerEntryId id, GroupId groupId);

    /**
     * Se já existe um estorno apontando para este lançamento.
     */
    boolean isReversed(LedgerEntryId id);
}
