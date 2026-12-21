package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.ReverseLedgerEntryCommand;
import com.futgestorapi.billing.application.port.out.*;
import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.billing.domain.model.LedgerEntryId;
import com.futgestorapi.billing.domain.model.LedgerEntryKind;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReverseOpeningCreditDateTest {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();
    private final LocalDate cutoff = TODAY.plusDays(10);

    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LoadLedgerEntryPort loadEntry = mock(LoadLedgerEntryPort.class);
    private final ListLedgerEntriesPort listEntries = mock(ListLedgerEntriesPort.class);
    private final LoadChargePort loadCharge = mock(LoadChargePort.class);
    private final SaveChargePort saveCharge = mock(SaveChargePort.class);
    private final SaveLedgerEntryPort saveLedger = mock(SaveLedgerEntryPort.class);
    private final MonthClosureGuardService monthGuard = mock(MonthClosureGuardService.class);

    private final ReverseLedgerEntryService service = new ReverseLedgerEntryService(managerAccess, loadEntry, listEntries, loadCharge, saveCharge, saveLedger, monthGuard);

    private LedgerEntry credit;

    @BeforeEach
    void setUp() {
        credit = LedgerEntry.openingCredit(LedgerEntryId.newId(), group, member, new BigDecimal("100.00"), cutoff,
                null, MANAGER, Instant.now());
        when(loadEntry.findByIdAndGroup(any(), any())).thenReturn(Optional.of(credit));
        when(loadEntry.isReversed(any())).thenReturn(false);
        when(listEntries.findByGroupAndMember(group, member)).thenReturn(List.of(credit));
    }

    private ReverseLedgerEntryCommand command(LocalDate date) {
        return new ReverseLedgerEntryCommand(group, credit.id().value(), date, null, MANAGER);
    }

    @Test
    @SuppressWarnings("unchecked")
    void withoutADateTheReversalOfAFutureDatedEntryUsesTheEntryDate() {
        service.execute(command(null));

        ArgumentCaptor<List<LedgerEntry>> captor = ArgumentCaptor.forClass(List.class);
        verify(saveLedger).saveAll(captor.capture());
        assertThat(captor.getValue()).singleElement().satisfies(reversal -> {
            assertThat(reversal.kind()).isEqualTo(LedgerEntryKind.REVERSAL);
            assertThat(reversal.occurredOn()).isEqualTo(cutoff);
        });
    }

    @Test
    void anExplicitFutureDateIsStillRejected() {
        assertThatThrownBy(() -> service.execute(command(TODAY.plusDays(1))))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        exception -> assertThat(exception.code()).isEqualTo("REVERSAL_IN_FUTURE"));
        verifyNoInteractions(saveLedger);
    }

    @Test
    void anExplicitDateBeforeTheEntryIsStillRejected() {
        assertThatThrownBy(() -> service.execute(command(TODAY)))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        exception -> assertThat(exception.code()).isEqualTo("LEDGER_REVERSAL_BEFORE_PAYMENT"));
        verifyNoInteractions(saveLedger);
    }
}
