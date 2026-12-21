package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BillingMonthClosureEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;

    private ResultActions send(MockHttpSession session, String url, String json) throws Exception {
        return mvc.perform(post(url).session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private Member newMember(Tenant tenant, String name) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null));
    }

    private static String openingBalance(Member member, String type) {
        return "{\"memberId\":\"" + member.id().value() + "\",\"type\":\"" + type
                + "\",\"amount\":10.00,\"cutoffDate\":\"2027-01-01\"}";
    }

    @Test
    void closeAndReopenKeepAnImmutableHistory() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String closeUrl = tenant.path("/billing/months/2026-12/close");
        String reopenUrl = tenant.path("/billing/months/2026-12/reopen");

        getAs(manager, tenant.path("/billing/months"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.months.length()").value(0))
                .andExpect(jsonPath("$.history.length()").value(0));

        send(manager, closeUrl, "{\"reason\":\"fim do mês\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2026-12"))
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.reason").value("fim do mês"));
        send(manager, closeUrl, "{}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("MONTH_ALREADY_CLOSED"));

        send(manager, reopenUrl, "{\"reason\":\"\"}").andExpect(status().is4xxClientError());
        send(manager, reopenUrl, "{\"reason\":\"corrigir valor da mensalidade\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"));
        send(manager, reopenUrl, "{\"reason\":\"corrigir de novo\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("MONTH_NOT_CLOSED"));

        getAs(manager, tenant.path("/billing/months"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.months.length()").value(1))
                .andExpect(jsonPath("$.months[0].status").value("OPEN"))
                .andExpect(jsonPath("$.history.length()").value(2))
                .andExpect(jsonPath("$.history[0].action").value("REOPEN"))
                .andExpect(jsonPath("$.history[0].reason").value("corrigir valor da mensalidade"))
                .andExpect(jsonPath("$.history[1].action").value("CLOSE"));
    }

    @Test
    void aClosedMonthBlocksOpeningDebtButNotOpeningCredit() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member debtor = newMember(tenant, "Devedor");
        Member creditor = newMember(tenant, "Credor");
        String openingUrl = tenant.path("/billing/opening-balances");

        send(manager, tenant.path("/billing/months/2026-12/close"), "{}").andExpect(status().isOk());

        send(manager, openingUrl, openingBalance(debtor, "DEBT"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("MONTH_CLOSED"));
        send(manager, openingUrl, openingBalance(creditor, "CREDIT")).andExpect(status().isCreated());

        send(manager, tenant.path("/billing/months/2026-12/reopen"), "{\"reason\":\"lançar dívida inicial\"}")
                .andExpect(status().isOk());
        send(manager, openingUrl, openingBalance(debtor, "DEBT")).andExpect(status().isCreated());
    }

    @Test
    void anInvalidMonthIsRejected() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        send(manager, tenant.path("/billing/months/2026-13/close"), "{}").andExpect(status().is4xxClientError());
    }

    @Test
    void onlyTheManagerOfTheGroupCanUseTheEndpoints() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession ordinary = login(tenant.memberEmail());
        MockHttpSession intruder = login(other.managerEmail());
        String closeUrl = tenant.path("/billing/months/2026-12/close");

        send(ordinary, closeUrl, "{}").andExpect(status().isForbidden());
        getAs(ordinary, tenant.path("/billing/months")).andExpect(status().isForbidden());
        send(intruder, closeUrl, "{}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
    }

    @Test
    void closingOneGroupDoesNotAffectAnother() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();

        send(login(tenant.managerEmail()), tenant.path("/billing/months/2026-12/close"), "{}")
                .andExpect(status().isOk());

        getAs(login(other.managerEmail()), other.path("/billing/months"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.months.length()").value(0));
    }
}
