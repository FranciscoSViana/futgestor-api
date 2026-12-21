package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LedgerEndpointIntegrationTest extends EndpointTestSupport {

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

    private void setMonthlyFee(MockHttpSession manager, Tenant tenant, String amount) throws Exception {
        putJson(manager, tenant.path("/monthly-fee"),
                "{\"effectiveFrom\":\"" + JAN + "\",\"amount\":" + amount + "}")
                .andExpect(status().isOk());
    }

    private void generate(MockHttpSession manager, Tenant tenant, String month) throws Exception {
        postJson(manager, billing(tenant, "/months/" + month + "/generate"), "").andExpect(status().isOk());
    }

    private String body(org.springframework.test.web.servlet.ResultActions actions) throws Exception {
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

    // ---------- fluxo completo ----------

    @Test
    void paymentCreditAutomaticOffsetAndReversalsWorkEndToEnd() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newOutfieldMember(tenant, "Jogador de Linha");
        setMonthlyFee(manager, tenant, "60.00");
        generate(manager, tenant, JAN);
        String janCharge = chargeIdOf(manager, tenant, JAN, member);
        String payments = billing(tenant, "/payments");

        // pagamento parcial
        postJson(manager, payments, paymentBody(member, janCharge, "20.00"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.appliedToCharge").value(20.0))
                .andExpect(jsonPath("$.addedToCredit").value(0.0))
                .andExpect(jsonPath("$.chargeStatus").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.chargeOutstanding").value(40.0));

        // paga mais do que devia: o excedente vira crédito
        postJson(manager, payments, paymentBody(member, janCharge, "50.00"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.appliedToCharge").value(40.0))
                .andExpect(jsonPath("$.addedToCredit").value(10.0))
                .andExpect(jsonPath("$.chargeStatus").value("PAID"))
                .andExpect(jsonPath("$.chargeOutstanding").value(0.0));

        getAs(manager, billing(tenant, "/members/" + member.id().value() + "/statement"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCharged").value(60.0))
                .andExpect(jsonPath("$.totalPaid").value(60.0))
                .andExpect(jsonPath("$.totalOutstanding").value(0.0))
                .andExpect(jsonPath("$.creditBalance").value(10.0))
                .andExpect(jsonPath("$.charges.length()").value(1))
                .andExpect(jsonPath("$.entries.length()").value(3));

        // o mês seguinte já nasce abatido pelo crédito
        generate(manager, tenant, FEB);
        getAs(manager, billing(tenant, "/members/" + member.id().value() + "/statement"))
                .andExpect(jsonPath("$.totalCharged").value(120.0))
                .andExpect(jsonPath("$.totalPaid").value(70.0))
                .andExpect(jsonPath("$.totalOutstanding").value(50.0))
                .andExpect(jsonPath("$.creditBalance").value(0.0))
                .andExpect(jsonPath("$.charges.length()").value(2))
                .andExpect(jsonPath("$.entries.length()").value(4));

        String json = statement(manager, tenant, member);
        String creditPayment = entryId(json, "@.kind=='PAYMENT' && @.amount==10.0");
        String application = entryId(json, "@.kind=='CREDIT_APPLICATION'");
        String reversalUrl = billing(tenant, "/ledger-entries/%s/reversal");

        // o crédito já foi usado: não dá para estornar o pagamento dele
        postJson(manager, reversalUrl.formatted(creditPayment), "{}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("REVERSAL_EXCEEDS_CREDIT"));

        // desfazer o abate reabre a cobrança e devolve o crédito
        postJson(manager, reversalUrl.formatted(application), "{\"note\":\"abate indevido\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chargeStatus").value("OPEN"))
                .andExpect(jsonPath("$.chargeOutstanding").value(60.0));
        getAs(manager, billing(tenant, "/members/" + member.id().value() + "/statement"))
                .andExpect(jsonPath("$.creditBalance").value(10.0))
                .andExpect(jsonPath("$.totalPaid").value(60.0));

        // um lançamento só é estornado uma vez
        postJson(manager, reversalUrl.formatted(application), "{}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ENTRY_ALREADY_REVERSED"));

        // agora o crédito está livre e o pagamento dele pode ser estornado (corpo opcional)
        postJson(manager, reversalUrl.formatted(creditPayment), "")
                .andExpect(status().isCreated());
        getAs(manager, billing(tenant, "/members/" + member.id().value() + "/statement"))
                .andExpect(jsonPath("$.creditBalance").value(0.0));
    }

    @Test
    void cancellingAChargeOnlyWorksWhenNothingWasPaid() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member unpaid = newOutfieldMember(tenant, "Sem Pagamento");
        Member paid = newOutfieldMember(tenant, "Com Pagamento");
        setMonthlyFee(manager, tenant, "60.00");
        generate(manager, tenant, JAN);
        String unpaidCharge = chargeIdOf(manager, tenant, JAN, unpaid);
        String paidCharge = chargeIdOf(manager, tenant, JAN, paid);
        postJson(manager, billing(tenant, "/payments"), paymentBody(paid, paidCharge, "10.00"))
                .andExpect(status().isCreated());

        postJson(manager, billing(tenant, "/charges/" + unpaidCharge + "/cancel"), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        postJson(manager, billing(tenant, "/charges/" + unpaidCharge + "/cancel"), "")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CHARGE_ALREADY_CANCELLED"));
        postJson(manager, billing(tenant, "/charges/" + paidCharge + "/cancel"), "")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CHARGE_HAS_PAYMENTS"));
    }

    // ---------- validação ----------

    @Test
    void invalidPaymentsAreRejectedAndNothingIsRecorded() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newOutfieldMember(tenant, "Jogador de Linha");
        String payments = billing(tenant, "/payments");

        postJson(manager, payments, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        postJson(manager, payments, "{\"memberId\":\"" + member.id().value() + "\",\"amount\":10.00,"
                + "\"occurredOn\":\"2026-12-01\",\"method\":\"CHEQUE\"}")
                .andExpect(status().isBadRequest());
        getAs(manager, billing(tenant, "/members/nao-e-um-uuid/statement")).andExpect(status().isBadRequest());

        postJson(manager, payments, paymentBody(member, null, "10.001"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("LEDGER_INVALID_AMOUNT"));
        postJson(manager, payments, paymentBody(member, null, "0"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("LEDGER_INVALID_AMOUNT"));
        postJson(manager, payments, paymentBody(member, null, "10.00").replace("2026-12-01", "2099-01-01"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("PAYMENT_IN_FUTURE"));
        postJson(manager, payments, "{\"memberId\":\"" + UUID.randomUUID() + "\",\"amount\":10.00,"
                + "\"occurredOn\":\"2026-12-01\",\"method\":\"PIX\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_IN_GROUP"));

        getAs(manager, billing(tenant, "/members/" + member.id().value() + "/statement"))
                .andExpect(jsonPath("$.entries.length()").value(0))
                .andExpect(jsonPath("$.creditBalance").value(0.0));
    }

    // ---------- autorização e isolamento ----------

    @Test
    void onlyTheManagerOfTheGroupCanUseTheLedger() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        MockHttpSession intruder = login(other.managerEmail());
        Member member = newOutfieldMember(tenant, "Jogador de Linha");
        String statementUrl = billing(tenant, "/members/" + member.id().value() + "/statement");
        String payload = paymentBody(member, null, "10.00");

        postJson(ordinary, billing(tenant, "/payments"), payload).andExpect(status().isForbidden());
        getAs(ordinary, statementUrl).andExpect(status().isForbidden());
        postJson(ordinary, billing(tenant, "/ledger-entries/" + UUID.randomUUID() + "/reversal"), "{}")
                .andExpect(status().isForbidden());
        postJson(ordinary, billing(tenant, "/charges/" + UUID.randomUUID() + "/cancel"), "")
                .andExpect(status().isForbidden());

        postJson(intruder, billing(tenant, "/payments"), payload)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
        getAs(intruder, statementUrl).andExpect(status().isForbidden());

        mvc.perform(get(statementUrl)).andExpect(status().isUnauthorized());

        getAs(manager, statementUrl).andExpect(jsonPath("$.entries.length()").value(0));
    }

    @Test
    void anotherGroupsChargesAndEntriesAreInvisibleEvenToItsOwnManager() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession intruder = login(other.managerEmail());
        Member member = newOutfieldMember(tenant, "Jogador de Linha");
        setMonthlyFee(manager, tenant, "60.00");
        generate(manager, tenant, JAN);
        String charge = chargeIdOf(manager, tenant, JAN, member);
        postJson(manager, billing(tenant, "/payments"), paymentBody(member, charge, "20.00"))
                .andExpect(status().isCreated());
        String entry = entryId(statement(manager, tenant, member), "@.kind=='PAYMENT'");

        postJson(intruder, billing(other, "/payments"), paymentBody(member, charge, "10.00"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHARGE_NOT_FOUND"));
        postJson(intruder, billing(other, "/ledger-entries/" + entry + "/reversal"), "{}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("LEDGER_ENTRY_NOT_FOUND"));
        postJson(intruder, billing(other, "/charges/" + charge + "/cancel"), "")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHARGE_NOT_FOUND"));
        getAs(intruder, billing(other, "/members/" + member.id().value() + "/statement"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.charges.length()").value(0))
                .andExpect(jsonPath("$.entries.length()").value(0));

        getAs(manager, billing(tenant, "/members/" + member.id().value() + "/statement"))
                .andExpect(jsonPath("$.totalPaid").value(20.0))
                .andExpect(jsonPath("$.entries.length()").value(1));
    }
}
