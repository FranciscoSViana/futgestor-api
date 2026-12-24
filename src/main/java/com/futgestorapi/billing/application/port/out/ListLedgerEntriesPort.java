package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;
import java.util.UUID;

public interface ListLedgerEntriesPort {

    /**
     * Lançamentos do membro, do mais recente para o mais antigo. Sempre filtrado pelo grupo.
     */
    List<LedgerEntry> findByGroupAndMember(GroupId groupId, UUID memberId);
}
