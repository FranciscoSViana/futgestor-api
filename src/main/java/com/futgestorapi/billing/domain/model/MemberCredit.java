package com.futgestorapi.billing.domain.model;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Saldo de crédito do membro: o que ele pagou além das cobranças (menos estornos disso), menos o que já foi abatido
 * em cobranças, mais o que voltou por estorno de abate. Única definição dessa conta; extrato, emissão do mês e
 * estorno usam esta classe.
 */
public final class MemberCredit {

    private MemberCredit() {
    }

    public static BigDecimal balance(List<LedgerEntry> entries) {
        Map<UUID, LedgerEntry> byId = new HashMap<>();
        for (LedgerEntry entry : entries) {
            byId.put(entry.id().value(), entry);
        }
        BigDecimal balance = BigDecimal.ZERO.setScale(2);
        for (LedgerEntry entry : entries) {
            switch (entry.kind()) {
                case PAYMENT -> {
                    if (entry.chargeId() == null) {
                        balance = balance.add(entry.amount());
                    }
                }
                case CREDIT_APPLICATION -> balance = balance.subtract(entry.amount());
                case OPENING_CREDIT -> balance = balance.add(entry.amount());
                case REVERSAL -> {
                    LedgerEntry original = byId.get(entry.reversesEntryId());
                    boolean undoesApplication = original != null && original.kind() == LedgerEntryKind.CREDIT_APPLICATION;
                    if (undoesApplication) {
                        balance = balance.add(entry.amount());
                    } else if (entry.chargeId() == null) {
                        balance = balance.subtract(entry.amount());
                    }
                }
            }
        }
        return balance;
    }
}
