package com.futgestorapi.billing.domain.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Regras do saldo inicial, num lugar só: usadas pelo lançamento individual e pela importação.
 */
public final class OpeningBalanceRules {

    private OpeningBalanceRules() {
    }

    /**
     * Mês da cobrança de dívida inicial: o mês anterior à data de corte.
     */
    public static YearMonth referenceMonth(LocalDate cutoffDate) {
        return YearMonth.from(cutoffDate).minusMonths(1);
    }

    /**
     * O membro já tem saldo inicial: uma cobrança de saldo inicial (mesmo cancelada) ou um crédito inicial não estornado.
     */
    public static boolean hasOpeningBalance(List<Charge> charges, List<LedgerEntry> entries) {
        boolean openingCharge = charges.stream().anyMatch(Charge::isOpeningBalance);
        Set<UUID> reversed = entries.stream()
                .filter(entry -> entry.kind() == LedgerEntryKind.REVERSAL)
                .map(LedgerEntry::reversesEntryId)
                .collect(Collectors.toSet());
        boolean openingCredit = entries.stream()
                .anyMatch(entry -> entry.kind() == LedgerEntryKind.OPENING_CREDIT
                        && !reversed.contains(entry.id().value()));
        return openingCharge || openingCredit;
    }

    public static boolean monthAlreadyBilled(List<Charge> charges, YearMonth month) {
        return charges.stream()
                .anyMatch(charge -> charge.adjustsChargeId() == null && charge.month().equals(month));
    }
}
