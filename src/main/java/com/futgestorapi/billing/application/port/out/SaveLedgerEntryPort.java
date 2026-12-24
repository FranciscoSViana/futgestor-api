package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.LedgerEntry;

import java.util.List;

public interface SaveLedgerEntryPort {

    /**
     * Só insere: o ledger é imutável (o banco recusa ‘UPDATE’ e DELETE). Grava todos ou nenhum.
     */
    List<LedgerEntry> saveAll(List<LedgerEntry> entries);
}
