package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GetCollectionReportCommand;
import com.futgestorapi.billing.application.command.GetDelinquencyReportCommand;
import com.futgestorapi.billing.application.command.GetEventChargesSummaryCommand;
import com.futgestorapi.billing.application.port.in.GetDelinquencyReportUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListEventChargesPort;
import com.futgestorapi.billing.application.port.out.ListOverdueChargesPort;
import com.futgestorapi.billing.application.result.*;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.ChargeLine;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BillingReportServicesTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final ListOverdueChargesPort overdue = mock(ListOverdueChargesPort.class);
    private final ListChargesPort listCharges = mock(ListChargesPort.class);
    private final ListEventChargesPort listEventCharges = mock(ListEventChargesPort.class);
    private final MemberDirectoryLookup directory = mock(MemberDirectoryLookup.class);

    private final GetDelinquencyReportService delinquency =
            new GetDelinquencyReportService(managerAccess, overdue, directory);
    private final GetCollectionReportService collection = new GetCollectionReportService(managerAccess, listCharges);
    private final GetEventChargesSummaryService eventSummary =
            new GetEventChargesSummaryService(managerAccess, listEventCharges);

    private Charge fee(UUID member, YearMonth month, LocalDate due, String amount) {
        return Charge.issue(group, member, month, due,
                List.of(ChargeLine.monthlyFee("Mensalidade", new BigDecimal(amount))));
    }

    @Test
    void delinquencyShowsNamesOrderedByDelayAndTheTotal() {
        when(directory.findAllOf(group)).thenReturn(List.of(new MemberName(ana, "Ana Souza"), new MemberName(bruno, "Bruno Lima")));
        when(overdue.findDueBefore(any(), any())).thenReturn(List.of(
                fee(bruno, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 20), "100"),
                fee(ana, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 10), "70")));

        DelinquencyReportResult report = delinquency.execute(
                new GetDelinquencyReportCommand(group, LocalDate.of(2027, 2, 1), MANAGER));

        assertThat(report.members()).extracting(DelinquentMemberResult::memberName)
                .containsExactly("Ana Souza", "Bruno Lima");
        assertThat(report.members().get(0).daysLate()).isEqualTo(22);
        assertThat(report.totalOutstanding()).isEqualByComparingTo("170.00");
        verify(managerAccess).requireManager(MANAGER, group);
    }

    @Test
    void delinquencyWithoutADateUsesToday() {
        DelinquencyReportResult report = delinquency.execute(new GetDelinquencyReportCommand(group, null, MANAGER));

        assertThat(report.asOf()).isNotNull();
        assertThat(report.members()).isEmpty();
        assertThat(report.totalOutstanding()).isEqualByComparingTo("0.00");
    }

    @Test
    void theCsvHasTheBomTheRowsAndTheTotal() {
        GetDelinquencyReportUseCase report = command -> new DelinquencyReportResult(
                LocalDate.of(2027, 2, 1), new BigDecimal("70.00"),
                List.of(new DelinquentMemberResult(ana, "Ana Souza", 1, new BigDecimal("70.00"),
                        LocalDate.of(2027, 1, 10), 22)));

        ExportFileResult file = new ExportDelinquencyReportService(report)
                .execute(new GetDelinquencyReportCommand(group, LocalDate.of(2027, 2, 1), MANAGER));

        String csv = new String(file.content(), StandardCharsets.UTF_8);
        assertThat(file.fileName()).isEqualTo("inadimplencia-2027-02-01.csv");
        assertThat(csv).startsWith("\uFEFF");
        assertThat(csv).contains("Ana Souza;1;70,00;10/01/2027;22");
        assertThat(csv).contains("Total em aberto;;70,00");
    }

    @Test
    void collectionSumsTheMonthsOfThePeriod() {
        when(listCharges.findByGroupAndMonth(any(), any())).thenAnswer(invocation -> {
            YearMonth month = invocation.getArgument(1);
            return List.of(fee(ana, month, month.atDay(10), "70"));
        });

        CollectionReportResult report = collection.execute(new GetCollectionReportCommand(
                group, YearMonth.of(2027, 1), YearMonth.of(2027, 3), MANAGER));

        assertThat(report.months()).hasSize(3);
        assertThat(report.billed()).isEqualByComparingTo("210.00");
        assertThat(report.paid()).isEqualByComparingTo("0.00");
        assertThat(report.outstanding()).isEqualByComparingTo("210.00");
        assertThat(report.months().get(0).billedByKind()).containsKey("MONTHLY_FEE");
    }

    @Test
    void anInvertedOrTooLongPeriodIsRejectedBeforeReadingAnything() {
        assertThatThrownBy(() -> collection.execute(new GetCollectionReportCommand(
                group, YearMonth.of(2027, 3), YearMonth.of(2027, 1), MANAGER)))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("REPORT_PERIOD_INVALID"));
        assertThatThrownBy(() -> collection.execute(new GetCollectionReportCommand(
                group, YearMonth.of(2025, 1), YearMonth.of(2027, 1), MANAGER)))
                .isInstanceOf(BusinessRuleException.class);
        verifyNoInteractions(listCharges);
    }

    @Test
    void theEventSummaryCountsActiveAndCancelledChargesSeparately() {
        UUID event = UUID.randomUUID();
        YearMonth month = YearMonth.of(2027, 1);
        Charge active = Charge.forEvent(group, ana, month, LocalDate.of(2027, 2, 10), event, "Churrasco",
                new BigDecimal("150")).applyPayment(new BigDecimal("50"));
        Charge cancelled = Charge.forEvent(group, bruno, month, LocalDate.of(2027, 2, 10), event, "Churrasco",
                new BigDecimal("150")).cancel();
        when(listEventCharges.findByGroupAndEvent(group, event)).thenReturn(List.of(active, cancelled));

        EventChargesSummaryResult summary = eventSummary.execute(
                new GetEventChargesSummaryCommand(group, event, MANAGER));

        assertThat(summary.chargeCount()).isEqualTo(1);
        assertThat(summary.cancelledCount()).isEqualTo(1);
        assertThat(summary.billed()).isEqualByComparingTo("150.00");
        assertThat(summary.paid()).isEqualByComparingTo("50.00");
        assertThat(summary.outstanding()).isEqualByComparingTo("100.00");
        assertThat(summary.items().get(0).status()).isEqualTo("PARTIALLY_PAID");
    }

    @Test
    void aNonManagerIsBlockedBeforeAnyRead() {
        doThrow(new IllegalStateException("sem acesso")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> delinquency.execute(new GetDelinquencyReportCommand(group, null, "intruso")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> collection.execute(new GetCollectionReportCommand(
                group, YearMonth.of(2027, 1), YearMonth.of(2027, 1), "intruso")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> eventSummary.execute(new GetEventChargesSummaryCommand(group, UUID.randomUUID(), "intruso")))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(overdue, listCharges, listEventCharges, directory);
    }
}
