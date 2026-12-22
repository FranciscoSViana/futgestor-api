package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

/**
 * Ações que aparecem na trilha de auditoria do billing.
 */
public enum AuditAction {
    PAYMENT,
    PAYMENT_REVERSAL,
    CREDIT_APPLICATION,
    OPENING_CREDIT,
    MONTH_CLOSED,
    MONTH_REOPENED;

    public static AuditAction parse(String raw) {
        if (raw != null) {
            for (AuditAction action : values()) {
                if (action.name().equalsIgnoreCase(raw.trim())) {
                    return action;
                }
            }
        }
        throw new BusinessRuleException("AUDIT_ACTION_INVALID", "Ação de auditoria inválida.");
    }

    public static AuditAction of(LedgerEntryKind kind) {
        if (kind == LedgerEntryKind.REVERSAL) {
            return PAYMENT_REVERSAL;
        }
        if (kind == LedgerEntryKind.CREDIT_APPLICATION) {
            return CREDIT_APPLICATION;
        }
        if (kind == LedgerEntryKind.OPENING_CREDIT) {
            return OPENING_CREDIT;
        }
        return PAYMENT;
    }

    public static AuditAction of(MonthClosureAction action) {
        return action == MonthClosureAction.CLOSE ? MONTH_CLOSED : MONTH_REOPENED;
    }
}
