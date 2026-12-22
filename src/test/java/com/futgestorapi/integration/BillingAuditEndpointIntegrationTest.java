package com.futgestorapi.integration;

import com.futgestorapi.billing.application.port.out.SaveLedgerEntryPort;
import com.futgestorapi.billing.application.port.out.SaveMonthClosurePort;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BillingAuditEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;
    @Autowired
    private SaveLedgerEntryPort saveLedgerEntryPort;
    @Autowired
    private SaveMonthClosurePort saveMonthClosurePort;

    private void seed(Tenant tenant) {
        GroupId group = new GroupId(tenant.groupId());
        Member ana = saveMemberPort.save(Member.register(
                group, "Ana Souza", null, MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null));
        Instant now = Instant.now();
        LedgerEntry payment = LedgerEntry.payment(LedgerEntryId.newId(), group, ana.id().value(), null,
                new BigDecimal("70.00"), LocalDate.now().minusDays(1), PaymentMethod.OTHER, "mensalidade",
                tenant.managerEmail(), now.minusSeconds(60));
        LedgerEntry reversal = LedgerEntry.reversalOf(LedgerEntryId.newId(), payment, LocalDate.now(), "erro",
                tenant.managerEmail(), now.minusSeconds(30));
        saveLedgerEntryPort.saveAll(List.of(payment, reversal));
        MonthClosure closed = MonthClosure.close(
                group, YearMonth.of(2027, 1), "fim do mês", tenant.managerEmail(), now);
        saveMonthClosurePort.save(closed, MonthClosureEvent.recording(MonthClosureAction.CLOSE, closed));
    }

    @Test
    void theTrailListsLedgerAndClosuresNewestFirst() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        seed(tenant);

        getAs(manager, tenant.path("/billing/audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.truncated").value(false))
                .andExpect(jsonPath("$.entries.length()").value(3))
                .andExpect(jsonPath("$.entries[0].action").value("MONTH_CLOSED"))
                .andExpect(jsonPath("$.entries[0].month").value("2027-01"))
                .andExpect(jsonPath("$.entries[1].action").value("PAYMENT_REVERSAL"))
                .andExpect(jsonPath("$.entries[2].action").value("PAYMENT"))
                .andExpect(jsonPath("$.entries[2].memberName").value("Ana Souza"))
                .andExpect(jsonPath("$.entries[2].amount").value(70.0))
                .andExpect(jsonPath("$.entries[2].actor").value(tenant.managerEmail()));
    }

    @Test
    void filtersByActionAndPeriodAndRejectsBadInput() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        seed(tenant);

        getAs(manager, tenant.path("/billing/audit?action=PAYMENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(1));
        getAs(manager, tenant.path("/billing/audit?from=2030-01-01&to=2030-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(0));
        getAs(manager, tenant.path("/billing/audit?action=xyz"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("AUDIT_ACTION_INVALID"));
        getAs(manager, tenant.path("/billing/audit?from=2025-01-01&to=2026-12-31"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("AUDIT_PERIOD_INVALID"));
        getAs(manager, tenant.path("/billing/audit?from=ontem"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyTheManagerOfTheGroupSeesItsTrail() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        seed(tenant);

        getAs(login(tenant.memberEmail()), tenant.path("/billing/audit")).andExpect(status().isForbidden());
        getAs(login(other.managerEmail()), tenant.path("/billing/audit")).andExpect(status().isForbidden());
        getAs(login(other.managerEmail()), other.path("/billing/audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(0));
    }
}
