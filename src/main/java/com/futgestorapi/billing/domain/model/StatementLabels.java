package com.futgestorapi.billing.domain.model;

import java.util.Map;

/**
 * Rótulos em português dos lançamentos. Valor sem rótulo conhecido sai com o próprio nome do enum.
 */
public final class StatementLabels {

    private static final Map<String, String> KINDS = Map.of(
            "PAYMENT", "Pagamento",
            "REVERSAL", "Estorno",
            "CREDIT_APPLICATION", "Crédito aplicado",
            "OPENING_CREDIT", "Crédito inicial");

    private static final Map<String, String> METHODS = Map.of(
            "PIX", "PIX",
            "CASH", "Dinheiro",
            "TRANSFER", "Transferência",
            "OTHER", "Outro");

    private StatementLabels() {
    }

    public static String kind(LedgerEntryKind kind) {
        return kind == null ? "" : KINDS.getOrDefault(kind.name(), kind.name());
    }

    public static String method(PaymentMethod method) {
        return method == null ? "" : METHODS.getOrDefault(method.name(), method.name());
    }
}
