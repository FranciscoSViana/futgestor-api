package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.Instant;
import java.util.List;

public interface ListLedgerEntriesByPeriodPort {

    /**
     * Lançamentos do grupo registrados em [from, to), sem ordem garantida. Sempre filtrado pelo grupo.
     */
    List<LedgerEntry> findRecordedBetween(GroupId groupId, Instant from, Instant to);
}
