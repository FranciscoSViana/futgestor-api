package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GetAuditTrailCommand;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesByPeriodPort;
import com.futgestorapi.billing.application.port.out.ListMonthClosureEventsPort;
import com.futgestorapi.billing.application.result.AuditEntryResult;
import com.futgestorapi.billing.application.result.AuditTrailResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GetAuditTrailServiceTest {

    private static final String MANAGER = "gestor@web.test";
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID ana = UUID.randomUUID();
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final ListLedgerEntriesByPeriodPort ledger = mock(ListLedgerEntriesByPeriodPort.class);
    private final ListMonthClosureEventsPort closures = mock(ListMonthClosureEventsPort.class);
    private final MemberDirectoryLookup directory = mock(MemberDirectoryLookup.class);
    private final GetAuditTrailService service =
            new GetAuditTrailService(managerAccess, ledger, closures, directory);

    private LedgerEntry payment(Instant at) {
        return LedgerEntry.payment(LedgerEntryId.newId(), group, ana, null, new BigDecimal("70.00"),
                LocalDate.now(ZONE), PaymentMethod.OTHER, "mensalidade", MANAGER, at);
    }

    @Test
    void mergesLedgerAndClosuresNewestFirstWithNames() {
        Instant now = Instant.now();
        when(directory.findAllOf(group)).thenReturn(List.of(new MemberName(ana, "Ana Souza")));
        LedgerEntry original = payment(now.minusSeconds(60));
        LedgerEntry reversal = LedgerEntry.reversalOf(
                LedgerEntryId.newId(), original, LocalDate.now(ZONE), "erro", MANAGER, now.minusSeconds(30));
        when(ledger.findRecordedBetween(any(), any(), any())).thenReturn(List.of(original, reversal));
        when(closures.findEventsByGroup(group)).thenReturn(List.of(new MonthClosureEvent(
                UUID.randomUUID(), group, YearMonth.of(2027, 1), MonthClosureAction.CLOSE, "fim do mês", MANAGER,
                now)));

        AuditTrailResult trail = service.execute(new GetAuditTrailCommand(group, null, null, null, MANAGER));

        assertThat(trail.truncated()).isFalse();
        assertThat(trail.entries()).extracting(AuditEntryResult::action)
                .containsExactly("MONTH_CLOSED", "PAYMENT_REVERSAL", "PAYMENT");
        assertThat(trail.entries().get(0).month()).isEqualTo(YearMonth.of(2027, 1));
        assertThat(trail.entries().get(0).memberName()).isNull();
        assertThat(trail.entries().get(2).memberName()).isEqualTo("Ana Souza");
        assertThat(trail.entries().get(2).actor()).isEqualTo(MANAGER);
        verify(managerAccess).requireManager(MANAGER, group);
    }

    @Test
    void theActionFilterKeepsOnlyThatAction() {
        Instant now = Instant.now();
        when(ledger.findRecordedBetween(any(), any(), any())).thenReturn(List.of(payment(now)));
        when(closures.findEventsByGroup(group)).thenReturn(List.of(new MonthClosureEvent(
                UUID.randomUUID(), group, YearMonth.of(2027, 1), MonthClosureAction.REOPEN, "ajuste", MANAGER, now)));

        assertThat(service.execute(new GetAuditTrailCommand(group, null, null, "month_reopened", MANAGER)).entries())
                .extracting(AuditEntryResult::action).containsExactly("MONTH_REOPENED");
        assertThat(service.execute(new GetAuditTrailCommand(group, null, null, "PAYMENT", MANAGER)).entries())
                .hasSize(1);
    }

    @Test
    void closuresOutsideThePeriodAreLeftOut() {
        when(closures.findEventsByGroup(group)).thenReturn(List.of(new MonthClosureEvent(
                UUID.randomUUID(), group, YearMonth.of(2020, 1), MonthClosureAction.CLOSE, null, MANAGER,
                Instant.parse("2020-02-01T12:00:00Z"))));

        assertThat(service.execute(new GetAuditTrailCommand(group, null, null, null, MANAGER)).entries()).isEmpty();
    }

    @Test
    void moreThan500EntriesAreTruncated() {
        Instant now = Instant.now();
        List<LedgerEntry> many = new java.util.ArrayList<>();
        for (int i = 0; i < GetAuditTrailService.MAX_ENTRIES + 1; i++) {
            many.add(payment(now.minusSeconds(i)));
        }
        when(ledger.findRecordedBetween(any(), any(), any())).thenReturn(many);

        AuditTrailResult trail = service.execute(new GetAuditTrailCommand(group, null, null, null, MANAGER));

        assertThat(trail.truncated()).isTrue();
        assertThat(trail.entries()).hasSize(GetAuditTrailService.MAX_ENTRIES);
    }

    @Test
    void badPeriodAndBadActionAreRejectedBeforeReading() {
        assertThatThrownBy(() -> service.execute(new GetAuditTrailCommand(
                group, LocalDate.of(2027, 3, 1), LocalDate.of(2027, 1, 1), null, MANAGER)))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("AUDIT_PERIOD_INVALID"));
        assertThatThrownBy(() -> service.execute(new GetAuditTrailCommand(
                group, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31), null, MANAGER)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.execute(new GetAuditTrailCommand(group, null, null, "xyz", MANAGER)))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("AUDIT_ACTION_INVALID"));
        verifyNoInteractions(ledger, closures);
    }

    @Test
    void aNonManagerIsBlockedBeforeAnyRead() {
        doThrow(new IllegalStateException("sem acesso")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(new GetAuditTrailCommand(group, null, null, null, "intruso")))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(ledger, closures, directory);
    }

    @Test
    void auditActionMapsEveryKind() {
        assertThat(AuditAction.parse(" payment ")).isEqualTo(AuditAction.PAYMENT);
        assertThat(AuditAction.of(com.futgestorapi.billing.domain.model.LedgerEntryKind.OPENING_CREDIT))
                .isEqualTo(AuditAction.OPENING_CREDIT);
        assertThat(AuditAction.of(com.futgestorapi.billing.domain.model.LedgerEntryKind.CREDIT_APPLICATION))
                .isEqualTo(AuditAction.CREDIT_APPLICATION);
    }
}
