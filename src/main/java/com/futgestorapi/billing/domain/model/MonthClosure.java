package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.Instant;
import java.time.YearMonth;
import java.util.Objects;

/**
 * Estado de fechamento de um mês de cobrança de um grupo. Mês fechado fica congelado: nada de gerar, regerar,
 * cancelar, pagar ou estornar cobranças dele até o gestor reabrir, com motivo.
 */
public record MonthClosure(
        GroupId groupId, YearMonth month, MonthClosureStatus status, Instant changedAt, String changedBy,
        String reason) {

    public static final int REASON_MAX = 200;
    public static final int REOPEN_REASON_MIN = 5;

    public MonthClosure {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(month, "month");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(changedAt, "changedAt");
        Objects.requireNonNull(changedBy, "changedBy");
    }

    public boolean isClosed() {
        return status == MonthClosureStatus.CLOSED;
    }

    /**
     * Fecha o mês. O motivo é opcional.
     */
    public static MonthClosure close(GroupId groupId, YearMonth month, String reason, String by, Instant now) {
        return new MonthClosure(groupId, month, MonthClosureStatus.CLOSED, now, by, normalizeReason(reason, false));
    }

    /**
     * Reabre o mês fechado. O motivo é obrigatório e fica no histórico.
     */
    public MonthClosure reopen(String reason, String by, Instant now) {
        if (!isClosed()) {
            throw new BusinessRuleException("MONTH_NOT_CLOSED", "O mês " + month + " não está fechado.");
        }
        return new MonthClosure(groupId, month, MonthClosureStatus.OPEN, now, by, normalizeReason(reason, true));
    }

    private static String normalizeReason(String raw, boolean required) {
        String reason = raw == null ? "" : raw.trim();
        if (required && reason.length() < REOPEN_REASON_MIN) {
            throw new BusinessRuleException("MONTH_REOPEN_REASON_REQUIRED",
                    "Informe o motivo da reabertura (mínimo de " + REOPEN_REASON_MIN + " caracteres).");
        }
        if (reason.length() > REASON_MAX) {
            throw new BusinessRuleException("MONTH_REASON_TOO_LONG",
                    "O motivo aceita no máximo " + REASON_MAX + " caracteres.");
        }
        return reason.isEmpty() ? null : reason;
    }
}
