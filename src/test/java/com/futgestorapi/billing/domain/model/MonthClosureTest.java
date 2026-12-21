package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MonthClosureTest {

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final YearMonth month = YearMonth.of(2026, 12);
    private final Instant now = Instant.parse("2026-12-21T20:00:00Z");

    private static void assertCode(Throwable thrown, String code) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessRuleException.class,
                exception -> assertThat(exception.code()).isEqualTo(code));
    }

    @Test
    void closingKeepsATrimmedReasonOrNoneAtAll() {
        MonthClosure withReason = MonthClosure.close(group, month, "  fim do mês  ", "gestor", now);
        MonthClosure withoutReason = MonthClosure.close(group, month, "   ", "gestor", now);

        assertThat(withReason.isClosed()).isTrue();
        assertThat(withReason.reason()).isEqualTo("fim do mês");
        assertThat(withoutReason.reason()).isNull();
    }

    @Test
    void closingRejectsAReasonOverTheLimit() {
        assertThatThrownBy(() -> MonthClosure.close(group, month, "x".repeat(201), "gestor", now))
                .satisfies(thrown -> assertCode(thrown, "MONTH_REASON_TOO_LONG"));
    }

    @Test
    void reopeningRequiresAMeaningfulReason() {
        MonthClosure closed = MonthClosure.close(group, month, null, "gestor", now);

        assertThatThrownBy(() -> closed.reopen(null, "gestor", now))
                .satisfies(thrown -> assertCode(thrown, "MONTH_REOPEN_REASON_REQUIRED"));
        assertThatThrownBy(() -> closed.reopen("   ", "gestor", now))
                .satisfies(thrown -> assertCode(thrown, "MONTH_REOPEN_REASON_REQUIRED"));
        assertThatThrownBy(() -> closed.reopen("abc", "gestor", now))
                .satisfies(thrown -> assertCode(thrown, "MONTH_REOPEN_REASON_REQUIRED"));
    }

    @Test
    void reopeningProducesAnOpenStateWithTheReason() {
        MonthClosure reopened = MonthClosure.close(group, month, null, "gestor", now)
                .reopen("correção de valor", "outro-gestor", now.plusSeconds(60));

        assertThat(reopened.isClosed()).isFalse();
        assertThat(reopened.status()).isEqualTo(MonthClosureStatus.OPEN);
        assertThat(reopened.reason()).isEqualTo("correção de valor");
        assertThat(reopened.changedBy()).isEqualTo("outro-gestor");
    }

    @Test
    void anOpenMonthCannotBeReopened() {
        MonthClosure open = new MonthClosure(group, month, MonthClosureStatus.OPEN, now, "gestor", "motivo ok");

        assertThatThrownBy(() -> open.reopen("outro motivo", "gestor", now))
                .satisfies(thrown -> assertCode(thrown, "MONTH_NOT_CLOSED"));
    }

    @Test
    void theEventMirrorsTheResultingState() {
        MonthClosure closed = MonthClosure.close(group, month, "fechado", "gestor", now);

        MonthClosureEvent event = MonthClosureEvent.recording(MonthClosureAction.CLOSE, closed);

        assertThat(event.action()).isEqualTo(MonthClosureAction.CLOSE);
        assertThat(event.groupId()).isEqualTo(group);
        assertThat(event.month()).isEqualTo(month);
        assertThat(event.reason()).isEqualTo("fechado");
        assertThat(event.performedBy()).isEqualTo("gestor");
        assertThat(event.performedAt()).isEqualTo(now);
    }
}
