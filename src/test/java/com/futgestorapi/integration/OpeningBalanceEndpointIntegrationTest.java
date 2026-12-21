package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OpeningBalanceEndpointIntegrationTest extends EndpointTestSupport {

    private static final String CUTOFF = "2027-01-01";

    @Autowired
    private SaveMemberPort saveMemberPort;

    private Member newMember(Tenant tenant) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), "Jogador de Linha", null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null));
    }

    private static String billing(Tenant tenant, String suffix) {
        return tenant.path("/billing" + suffix);
    }

    private static String body(ResultActions actions) throws Exception {
        return actions.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static String opening(Member member, String type, String amount, String cutoff) {
        return "{\"memberId\":\"" + member.id().value() + "\",\"type\":\"" + type + "\",\"amount\":" + amount
                + ",\"cutoffDate\":\"" + cutoff + "\"}";
    }

    private ResultActions statement(MockHttpSession manager, Tenant tenant, Member member) throws Exception {
        return getAs(manager, billing(tenant, "/members/" + member.id().value() + "/statement"));
    }

    @Test
    void openingDebtShowsInTheStatementAndCanBePaid() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newMember(tenant);
        String url = billing(tenant, "/opening-balances");

        String created = body(postJson(manager, url, opening(member, "DEBT", "150.00", CUTOFF))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("DEBT"))
                .andExpect(jsonPath("$.referenceMonth").value("2026-12"))
                .andExpect(jsonPath("$.entryId").doesNotExist()));
        String chargeId = JsonPath.read(created, "$.chargeId");

        statement(manager, tenant, member)
                .andExpect(jsonPath("$.totalCharged").value(150.0))
                .andExpect(jsonPath("$.totalOutstanding").value(150.0))
                .andExpect(jsonPath("$.charges.length()").value(1));

        postJson(manager, url, opening(member, "CREDIT", "10.00", CUTOFF))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("OPENING_BALANCE_ALREADY_SET"));

        postJson(manager, billing(tenant, "/payments"),
                "{\"memberId\":\"" + member.id().value() + "\",\"chargeId\":\"" + chargeId
                        + "\",\"amount\":50.00,\"occurredOn\":\"2026-12-01\",\"method\":\"PIX\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chargeStatus").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.chargeOutstanding").value(100.0));
    }

    @Test
    void openingCreditIsOffsetByTheFirstGeneratedMonth() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newMember(tenant);
        putJson(manager, tenant.path("/monthly-fee"), "{\"effectiveFrom\":\"2027-01\",\"amount\":60.00}")
                .andExpect(status().isOk());

        postJson(manager, billing(tenant, "/opening-balances"), opening(member, "CREDIT", "100.00", CUTOFF))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("CREDIT"))
                .andExpect(jsonPath("$.chargeId").doesNotExist());
        statement(manager, tenant, member).andExpect(jsonPath("$.creditBalance").value(100.0));

        postJson(manager, billing(tenant, "/months/2027-01/generate"), "").andExpect(status().isOk());

        String json = body(statement(manager, tenant, member)
                .andExpect(jsonPath("$.totalCharged").value(60.0))
                .andExpect(jsonPath("$.totalPaid").value(60.0))
                .andExpect(jsonPath("$.creditBalance").value(40.0))
                .andExpect(jsonPath("$.entries.length()").value(2)));

        // o crédito inicial já foi usado em parte: não dá para estornar tudo
        List<String> ids = JsonPath.read(json, "$.entries[?(@.kind=='OPENING_CREDIT')].id");
        postJson(manager, billing(tenant, "/ledger-entries/" + ids.get(0) + "/reversal"), "{}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("REVERSAL_EXCEEDS_CREDIT"));
    }

    @Test
    void regeneratingThePreviousMonthNeverRewritesTheOpeningDebt() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newMember(tenant);
        putJson(manager, tenant.path("/monthly-fee"), "{\"effectiveFrom\":\"2026-12\",\"amount\":60.00}")
                .andExpect(status().isOk());
        postJson(manager, billing(tenant, "/opening-balances"), opening(member, "DEBT", "150.00", CUTOFF))
                .andExpect(status().isCreated());

        postJson(manager, billing(tenant, "/months/2026-12/regenerate"), "{\"chargeDifference\":false}")
                .andExpect(status().isOk());

        statement(manager, tenant, member)
                .andExpect(jsonPath("$.totalCharged").value(150.0))
                .andExpect(jsonPath("$.charges.length()").value(1));
    }

    @Test
    void invalidRequestsAreRejected() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newMember(tenant);
        String url = billing(tenant, "/opening-balances");

        postJson(manager, url, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        postJson(manager, url, opening(member, "OTHER", "10.00", CUTOFF)).andExpect(status().isBadRequest());
        postJson(manager, url, opening(member, "DEBT", "10.00", "2027-01-15"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("OPENING_CUTOFF_NOT_MONTH_START"));
        postJson(manager, url, opening(member, "DEBT", "10.001", CUTOFF))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("LEDGER_INVALID_AMOUNT"));

        statement(manager, tenant, member).andExpect(jsonPath("$.charges.length()").value(0));
    }

    @Test
    void anUnusedOpeningCreditCanBeReversedBeforeTheCutoffAndEnteredAgain() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newMember(tenant);
        String url = billing(tenant, "/opening-balances");

        postJson(manager, url, opening(member, "CREDIT", "100.00", CUTOFF)).andExpect(status().isCreated());
        String json = body(statement(manager, tenant, member));
        List<String> ids = JsonPath.read(json, "$.entries[?(@.kind=='OPENING_CREDIT')].id");

        postJson(manager, billing(tenant, "/ledger-entries/" + ids.get(0) + "/reversal"), "{}")
                .andExpect(status().isCreated());
        statement(manager, tenant, member).andExpect(jsonPath("$.creditBalance").value(0.0));

        postJson(manager, url, opening(member, "CREDIT", "80.00", CUTOFF)).andExpect(status().isCreated());
        statement(manager, tenant, member).andExpect(jsonPath("$.creditBalance").value(80.0));
    }

    @Test
    void onlyTheManagerOfTheGroupCanSetOpeningBalances() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession ordinary = login(tenant.memberEmail());
        MockHttpSession intruder = login(other.managerEmail());
        Member member = newMember(tenant);
        String payload = opening(member, "DEBT", "10.00", CUTOFF);

        postJson(ordinary, billing(tenant, "/opening-balances"), payload).andExpect(status().isForbidden());
        postJson(intruder, billing(tenant, "/opening-balances"), payload)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
        mvc.perform(get(billing(tenant, "/opening-balances"))).andExpect(status().isUnauthorized());

        // o gestor de outro grupo não enxerga o membro deste grupo
        postJson(intruder, billing(other, "/opening-balances"), payload)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_IN_GROUP"));
    }
}
