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

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Mês fechado congela gerar, regerar, cancelar, pagar e estornar cobranças do mês.
 */
class BillingMonthClosureGuardIntegrationTest extends EndpointTestSupport {

    private static final String JAN = "2027-01";
    private static final String FEB = "2027-02";

    @Autowired
    private SaveMemberPort saveMemberPort;

    // ---------- apoio ----------

    private Member newOutfieldMember(Tenant tenant, String name) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null));
    }

    private static String billing(Tenant tenant, String suffix) {
        return tenant.path("/billing" + suffix);
    }

    private void setMonthlyFee(MockHttpSession manager, Tenant tenant) throws Exception {
        putJson(manager, tenant.path("/monthly-fee"),
                "{\"effectiveFrom\":\"" + JAN + "\",\"amount\":60.00}")
                .andExpect(status().isOk());
    }

    private void generate(MockHttpSession manager, Tenant tenant, String month) throws Exception {
        postJson(manager, billing(tenant, "/months/" + month + "/generate"), "").andExpect(status().isOk());
    }

    private void close(MockHttpSession manager, Tenant tenant, String month) throws Exception {
        postJson(manager, billing(tenant, "/months/" + month + "/close"), "{}").andExpect(status().isOk());
    }

    private void reopen(MockHttpSession manager, Tenant tenant, String month) throws Exception {
        postJson(manager, billing(tenant, "/months/" + month + "/reopen"), "{\"reason\":\"ajuste combinado\"}")
                .andExpect(status().isOk());
    }

    private String body(ResultActions actions) throws Exception {
        return actions.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private String chargeIdOf(MockHttpSession manager, Tenant tenant, String month, Member member) throws Exception {
        String json = body(getAs(manager, billing(tenant, "/months/" + month + "/charges")));
        List<String> ids = JsonPath.read(json, "$[?(@.memberId=='" + member.id().value() + "')].id");
        return ids.get(0);
    }

    private String statement(MockHttpSession manager, Tenant tenant, Member member) throws Exception {
        return body(getAs(manager, billing(tenant, "/members/" + member.id().value() + "/statement"))
                .andExpect(status().isOk()));
    }

    private static String entryId(String statementJson, String filter) {
        List<String> ids = JsonPath.read(statementJson, "$.entries[?(" + filter + ")].id");
        return ids.get(0);
    }

    private static String paymentBody(Member member, String chargeId, String amount) {
        return "{\"memberId\":\"" + member.id().value() + "\","
                + (chargeId == null ? "" : "\"chargeId\":\"" + chargeId + "\",")
                + "\"amount\":" + amount + ",\"occurredOn\":\"2026-12-01\",\"method\":\"PIX\"}";
    }

    // ---------- testes ----------

    @Test
    void aClosedMonthBlocksGenerateRegenerateAndCancel() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newOutfieldMember(tenant, "Jogador de Linha");
        setMonthlyFee(manager, tenant);
        generate(manager, tenant, JAN);
        String charge = chargeIdOf(manager, tenant, JAN, member);

        close(manager, tenant, JAN);

        postJson(manager, billing(tenant, "/months/" + JAN + "/generate"), "")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("MONTH_CLOSED"));
        postJson(manager, billing(tenant, "/months/" + JAN + "/regenerate"), "{\"chargeDifference\":false}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("MONTH_CLOSED"));
        postJson(manager, billing(tenant, "/charges/" + charge + "/cancel"), "")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("MONTH_CLOSED"));
        getAs(manager, billing(tenant, "/months/" + JAN + "/charges"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].total").value(60.0));

        reopen(manager, tenant, JAN);

        postJson(manager, billing(tenant, "/charges/" + charge + "/cancel"), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void aClosedMonthBlocksPaymentsAndReversalsOnItsChargesButNotLooseCredit() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newOutfieldMember(tenant, "Jogador de Linha");
        setMonthlyFee(manager, tenant);
        generate(manager, tenant, JAN);
        String charge = chargeIdOf(manager, tenant, JAN, member);
        String payments = billing(tenant, "/payments");

        postJson(manager, payments, paymentBody(member, charge, "20.00")).andExpect(status().isCreated());
        String payment = entryId(statement(manager, tenant, member), "@.kind=='PAYMENT'");

        close(manager, tenant, JAN);

        postJson(manager, payments, paymentBody(member, charge, "10.00"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("MONTH_CLOSED"));
        postJson(manager, billing(tenant, "/ledger-entries/" + payment + "/reversal"), "{}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("MONTH_CLOSED"));
        getAs(manager, billing(tenant, "/members/" + member.id().value() + "/statement"))
                .andExpect(jsonPath("$.totalPaid").value(20.0))
                .andExpect(jsonPath("$.entries.length()").value(1));

        // pagamento avulso (sem cobrança) não pertence a mês: segue liberado
        postJson(manager, payments, paymentBody(member, null, "15.00")).andExpect(status().isCreated());

        reopen(manager, tenant, JAN);

        postJson(manager, billing(tenant, "/ledger-entries/" + payment + "/reversal"), "{}")
                .andExpect(status().isCreated());
        getAs(manager, billing(tenant, "/members/" + member.id().value() + "/statement"))
                .andExpect(jsonPath("$.totalOutstanding").value(60.0))
                .andExpect(jsonPath("$.creditBalance").value(15.0));
    }

    @Test
    void closingOneMonthDoesNotAffectOtherMonthsOrOtherGroups() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession otherManager = login(other.managerEmail());
        newOutfieldMember(tenant, "Jogador de Linha");
        newOutfieldMember(other, "Jogador de Linha");
        setMonthlyFee(manager, tenant);
        setMonthlyFee(otherManager, other);

        close(manager, tenant, JAN);

        generate(manager, tenant, FEB);
        getAs(manager, billing(tenant, "/months/" + FEB + "/charges")).andExpect(jsonPath("$.length()").value(1));

        generate(otherManager, other, JAN);
        getAs(otherManager, billing(other, "/months/" + JAN + "/charges")).andExpect(jsonPath("$.length()").value(1));
    }
}
