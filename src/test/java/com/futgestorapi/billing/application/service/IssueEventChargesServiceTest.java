package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.EventChargeShareCommand;
import com.futgestorapi.billing.application.command.IssueEventChargesCommand;
import com.futgestorapi.billing.application.port.out.*;
import com.futgestorapi.billing.application.result.IssueEventChargesResult;
import com.futgestorapi.billing.domain.exception.EventChargesAlreadyIssuedException;
import com.futgestorapi.billing.domain.model.BillingSettings;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.billing.domain.model.LedgerEntryId;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.junit.jupiter.api.BeforeEach; // NOVO
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class IssueEventChargesServiceTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID event = UUID.randomUUID();
    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();
    private final LocalDate eventDate = LocalDate.of(2027, 1, 23);

    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final MonthClosureGuardService monthGuard = mock(MonthClosureGuardService.class);
    private final LoadBillingSettingsPort settings = mock(LoadBillingSettingsPort.class);
    private final ListEventChargesPort listEventCharges = mock(ListEventChargesPort.class);
    private final SaveChargePort saveCharge = mock(SaveChargePort.class);
    private final ListLedgerEntriesPort listLedger = mock(ListLedgerEntriesPort.class);
    private final SaveLedgerEntryPort saveLedger = mock(SaveLedgerEntryPort.class);
    private final MemberDirectoryLookup directory = mock(MemberDirectoryLookup.class);
    private final List<Charge> saved = new ArrayList<>();

    private final IssueEventChargesService service = new IssueEventChargesService(
            managerAccess, monthGuard, settings, listEventCharges, saveCharge, listLedger, saveLedger, directory);

    @BeforeEach
        // NOVO
    void stubTheCollaboratorsOnce() { // NOVO
        when(directory.findAllOf(group)).thenReturn(List.of(new MemberName(ana, "Ana"), new MemberName(bruno, "Bruno"))); // NOVO
        when(saveCharge.saveAll(any())).thenAnswer(invocation -> { // NOVO
            List<Charge> charges = invocation.getArgument(0); // NOVO
            saved.addAll(charges); // NOVO
            return charges; // NOVO
        }); // NOVO
    } // NOVO

    private IssueEventChargesCommand command(EventChargeShareCommand... shares) {
        return new IssueEventChargesCommand(group, event, "Churrasco 23/01", eventDate, List.of(shares), MANAGER);
    }

    private EventChargeShareCommand share(UUID member, String amount) {
        return new EventChargeShareCommand(member, new BigDecimal(amount));
    }

    @Test
    void issuesOneEventChargePerMemberInTheEventMonthDueNextMonth() {
        IssueEventChargesResult result = service.execute(command(share(ana, "150.00"), share(bruno, "300.00"))); // NOVO

        assertThat(result.chargesCreated()).isEqualTo(2);
        assertThat(result.totalCharged()).isEqualByComparingTo("450.00");
        assertThat(saved).allSatisfy(charge -> {
            assertThat(charge.eventId()).isEqualTo(event);
            assertThat(charge.month()).isEqualTo(YearMonth.of(2027, 1));
            assertThat(charge.dueDate()).isEqualTo(LocalDate.of(2027, 2, 10));
            assertThat(charge.lines().get(0).description()).isEqualTo("Churrasco 23/01");
        });
        verify(managerAccess).requireManager(MANAGER, group);
        verify(saveLedger, never()).saveAll(any());
    }

    @Test
    void usesTheGroupsDueDay() {
        when(settings.findByGroup(group)).thenReturn(Optional.of(new BillingSettings(group, 5)));

        service.execute(command(share(ana, "50.00"))); // NOVO

        assertThat(saved.get(0).dueDate()).isEqualTo(LocalDate.of(2027, 2, 5));
    }

    @Test
    void aClosedMonthBlocksEverything() {
        doThrow(new BusinessRuleException("MONTH_CLOSED", "fechado")).when(monthGuard).requireOpen(any(), any());

        assertThatThrownBy(() -> service.execute(command(share(ana, "50.00")))) // NOVO
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("MONTH_CLOSED"));
        verify(saveCharge, never()).saveAll(any());
    }

    @Test
    void anEventAlreadyBilledIsRejected() {
        Charge existing = Charge.forEvent(group, ana, YearMonth.of(2027, 1), LocalDate.of(2027, 2, 10), event, "x",
                BigDecimal.TEN);
        when(listEventCharges.findByGroupAndEvent(group, event)).thenReturn(List.of(existing));

        assertThatThrownBy(() -> service.execute(command(share(ana, "50.00")))) // NOVO
                .isInstanceOf(EventChargesAlreadyIssuedException.class);
        verify(saveCharge, never()).saveAll(any());
    }

    @Test
    void cancelledChargesDoNotCountSoTheEventCanBeBilledAgain() {
        Charge cancelled = Charge.forEvent(group, ana, YearMonth.of(2027, 1), LocalDate.of(2027, 2, 10), event, "x",
                BigDecimal.TEN).cancel();
        when(listEventCharges.findByGroupAndEvent(group, event)).thenReturn(List.of(cancelled));

        IssueEventChargesResult result = service.execute(command(share(ana, "50.00"))); // NOVO

        assertThat(result.chargesCreated()).isEqualTo(1);
    }

    @Test
    void existingCreditIsAppliedToTheEventCharge() {
        when(listLedger.findByGroupAndMember(group, ana)).thenReturn(List.of(LedgerEntry.openingCredit(
                LedgerEntryId.newId(), group, ana, new BigDecimal("20.00"), LocalDate.of(2027, 1, 1), "crédito",
                "sistema", Instant.now())));

        service.execute(command(share(ana, "50.00"), share(bruno, "50.00"))); // NOVO

        Charge anaCharge = saved.stream().filter(c -> c.memberId().equals(ana)).findFirst().orElseThrow();
        Charge brunoCharge = saved.stream().filter(c -> c.memberId().equals(bruno)).findFirst().orElseThrow();
        assertThat(anaCharge.paidAmount()).isEqualByComparingTo("20.00");
        assertThat(brunoCharge.paidAmount()).isEqualByComparingTo("0.00");
        verify(saveLedger).saveAll(any());
    }

    @Test
    void noSharesUnknownOrRepeatedMembersAreRejectedAndNothingIsSaved() {
        assertThatThrownBy(() -> service.execute(command())) // NOVO
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("EVENT_NO_SHARES"));
        assertThatThrownBy(() -> service.execute(command(share(UUID.randomUUID(), "10.00")))) // NOVO
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("EVENT_MEMBER_NOT_FOUND"));
        assertThatThrownBy(() -> service.execute(command(share(ana, "10.00"), share(ana, "10.00")))) // NOVO
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("EVENT_SHARE_DUPLICATED"));
        verify(saveCharge, never()).saveAll(any());
    }
}
