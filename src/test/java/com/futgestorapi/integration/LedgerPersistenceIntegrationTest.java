package com.futgestorapi.integration;

import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.port.out.LoadLedgerEntryPort;
import com.futgestorapi.billing.application.port.out.SaveLedgerEntryPort;
import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.billing.domain.model.LedgerEntryId;
import com.futgestorapi.billing.domain.model.PaymentMethod;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LedgerPersistenceIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveLedgerEntryPort saveLedgerEntryPort;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ListLedgerEntriesPort listLedgerEntriesPort;

    @Autowired
    private LoadLedgerEntryPort loadLedgerEntryPort;

    @Test
    void savesAndReadsBackAPaymentWithoutLosingPrecisionOrFields() {
        GroupId group = new GroupId(newTenant().groupId());
        LedgerEntryId id = LedgerEntryId.newId();
        LedgerEntry entry = LedgerEntry.payment(id, group, UUID.randomUUID(), null, new BigDecimal("70.5"),
                LocalDate.of(2027, 1, 10), PaymentMethod.TRANSFER, "obs", "gestor@web.test",
                Instant.parse("2027-01-10T12:00:00Z"));

        List<LedgerEntry> saved = saveLedgerEntryPort.saveAll(List.of(entry));

        assertThat(saved).singleElement().isEqualTo(entry);
        String method = jdbc.queryForObject(
                "SELECT method FROM billing_ledger_entries WHERE id = ? AND amount = 70.50 AND charge_id IS NULL",
                String.class, id.value());
        assertThat(method).isEqualTo("TRANSFER");
    }

    @Test
    void listsOnlyTheMembersEntriesOfThatGroupNewestFirst() {
        GroupId group = new GroupId(newTenant().groupId());
        GroupId otherGroup = new GroupId(newTenant().groupId());
        UUID member = UUID.randomUUID();
        Instant at = Instant.parse("2027-01-10T12:00:00Z");

        LedgerEntry older = LedgerEntry.payment(LedgerEntryId.newId(), group, member, null, new BigDecimal("10.00"),
                LocalDate.of(2027, 1, 5), PaymentMethod.PIX, null, "gestor@web.test", at);
        LedgerEntry newer = LedgerEntry.payment(LedgerEntryId.newId(), group, member, null, new BigDecimal("20.00"),
                LocalDate.of(2027, 1, 20), PaymentMethod.CASH, null, "gestor@web.test", at);
        LedgerEntry foreignGroup = LedgerEntry.payment(LedgerEntryId.newId(), otherGroup, member, null,
                new BigDecimal("99.00"), LocalDate.of(2027, 1, 7), PaymentMethod.PIX, null, "gestor@web.test", at);
        saveLedgerEntryPort.saveAll(List.of(older, newer, foreignGroup));

        List<LedgerEntry> listed = listLedgerEntriesPort.findByGroupAndMember(group, member);

        assertThat(listed).extracting(LedgerEntry::id).containsExactly(newer.id(), older.id());
        assertThat(listLedgerEntriesPort.findByGroupAndMember(group, UUID.randomUUID())).isEmpty();
    }

    @Test
    void findsAnEntryOnlyInItsGroupAndKnowsWhenItWasReversed() {
        GroupId group = new GroupId(newTenant().groupId());
        GroupId otherGroup = new GroupId(newTenant().groupId());
        Instant at = Instant.parse("2027-01-10T12:00:00Z");
        LedgerEntry payment = LedgerEntry.payment(LedgerEntryId.newId(), group, UUID.randomUUID(), null,
                new BigDecimal("40.00"), LocalDate.of(2027, 1, 5), PaymentMethod.PIX, null, "gestor@web.test", at);
        saveLedgerEntryPort.saveAll(List.of(payment));

        assertThat(loadLedgerEntryPort.findByIdAndGroup(payment.id(), group).map(LedgerEntry::id))
                .contains(payment.id());
        assertThat(loadLedgerEntryPort.findByIdAndGroup(payment.id(), otherGroup)).isEmpty();
        assertThat(loadLedgerEntryPort.isReversed(payment.id())).isFalse();

        saveLedgerEntryPort.saveAll(List.of(LedgerEntry.reversalOf(
                LedgerEntryId.newId(), payment, LocalDate.of(2027, 1, 12), null, "gestor@web.test", at)));

        assertThat(loadLedgerEntryPort.isReversed(payment.id())).isTrue();
    }
}
