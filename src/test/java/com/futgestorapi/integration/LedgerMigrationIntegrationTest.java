package com.futgestorapi.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LedgerMigrationIntegrationTest extends EndpointTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    private UUID insertPayment(UUID groupId, String amount) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO billing_ledger_entries
                    (id, group_id, member_id, kind, amount, occurred_on, method, recorded_by, recorded_at)
                VALUES (?, ?, ?, 'PAYMENT', ?::numeric, CURRENT_DATE, 'PIX', 'gestor@web.test', now())
                """, id, groupId, UUID.randomUUID(), amount);
        return id;
    }

    private void insertReversal(UUID groupId, UUID reverses) {
        jdbc.update("""
                INSERT INTO billing_ledger_entries
                    (id, group_id, member_id, kind, amount, occurred_on, method, reverses_entry_id,
                     recorded_by, recorded_at)
                VALUES (?, ?, ?, 'REVERSAL', 70.00, CURRENT_DATE, 'PIX', ?, 'gestor@web.test', now())
                """, UUID.randomUUID(), groupId, UUID.randomUUID(), reverses);
    }

    @Test
    void entriesCanBeInsertedButNeverUpdatedOrDeleted() {
        UUID groupId = newTenant().groupId();
        UUID id = insertPayment(groupId, "70.00");

        assertThatThrownBy(() -> jdbc.update("UPDATE billing_ledger_entries SET amount = 1.00 WHERE id = ?", id))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.update("DELETE FROM billing_ledger_entries WHERE id = ?", id))
                .isInstanceOf(DataAccessException.class);

        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM billing_ledger_entries WHERE id = ? AND amount = 70.00", Integer.class, id);
        assertThat(count).isEqualTo(1);
    }

    @Test
    void databaseRejectsNonPositiveAmountsAndInconsistentReversals() {
        UUID groupId = newTenant().groupId();

        assertThatThrownBy(() -> insertPayment(groupId, "0.00")).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> insertPayment(groupId, "-5.00")).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO billing_ledger_entries
                    (id, group_id, member_id, kind, amount, occurred_on, method, recorded_by, recorded_at)
                VALUES (?, ?, ?, 'REVERSAL', 10.00, CURRENT_DATE, 'PIX', 'gestor@web.test', now())
                """, UUID.randomUUID(), groupId, UUID.randomUUID()))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void aPaymentCanBeReversedOnlyOnce() {
        UUID groupId = newTenant().groupId();
        UUID payment = insertPayment(groupId, "70.00");

        insertReversal(groupId, payment);

        assertThatThrownBy(() -> insertReversal(groupId, payment)).isInstanceOf(DataAccessException.class);
    }
}
