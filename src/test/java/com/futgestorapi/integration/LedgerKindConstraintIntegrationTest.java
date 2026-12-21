package com.futgestorapi.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LedgerKindConstraintIntegrationTest extends EndpointTestSupport {

    private static final String INSERT = """
            INSERT INTO billing_ledger_entries
              (id, group_id, member_id, charge_id, kind, amount, occurred_on, method, note,
               reverses_entry_id, recorded_by, recorded_at)
            VALUES (?, ?, ?, NULL, ?, 10.00, DATE '2027-01-10', 'OTHER', NULL, NULL, 'sistema', now())
            """;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void creditApplicationWithoutChargeIsRejectedByTheDatabase() {
        UUID group = newTenant().groupId();

        assertThatThrownBy(() -> jdbc.update(INSERT, UUID.randomUUID(), group, UUID.randomUUID(), "CREDIT_APPLICATION"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void unknownKindIsStillRejected() {
        UUID group = newTenant().groupId();

        assertThatThrownBy(() -> jdbc.update(INSERT, UUID.randomUUID(), group, UUID.randomUUID(), "QUALQUER"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
