package com.futgestorapi.integration;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import java.time.YearMonth;
import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PlanEndpointIntegrationTest extends EndpointTestSupport {

    private static final String NOW = YearMonth.now().toString();
    private static final String IN_2 = YearMonth.now().plusMonths(2).toString();
    private static final String IN_3 = YearMonth.now().plusMonths(3).toString();

    private static String surchargeBody(String name) {
        return "{\"name\":\"" + name + "\",\"amount\":10.00,\"firstMonth\":\"" + NOW + "\",\"recurring\":true}";
    }

    private static String grantBody(UUID memberId) {
        return "{\"memberId\":\"" + memberId + "\",\"from\":\"" + NOW + "\",\"reason\":\"Goleiro\"}";
    }

    // ---------- política ----------

    @Test
    void policyDefaultsCanBeReadByEveryoneAndChangedOnlyByTheManager() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        String url = tenant.path("/fee-policy");
        String body = "{\"goalkeeperExempt\":false,\"onLeaveCharged\":true,\"midMonthEntry\":\"FULL\"}";

        getAs(ordinary, url)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goalkeeperExempt").value(true))
                .andExpect(jsonPath("$.onLeaveCharged").value(false))
                .andExpect(jsonPath("$.midMonthEntry").value("PRORATED"));

        putJson(ordinary, url, body).andExpect(status().isForbidden());
        getAs(ordinary, url).andExpect(jsonPath("$.midMonthEntry").value("PRORATED"));

        putJson(manager, url, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goalkeeperExempt").value(false))
                .andExpect(jsonPath("$.onLeaveCharged").value(true))
                .andExpect(jsonPath("$.midMonthEntry").value("FULL"));
        getAs(ordinary, url)
                .andExpect(jsonPath("$.goalkeeperExempt").value(false))
                .andExpect(jsonPath("$.midMonthEntry").value("FULL"));
    }

    @Test
    void invalidPolicyIs400AndKeepsTheStoredPolicy() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String url = tenant.path("/fee-policy");

        putJson(manager, url, "{\"goalkeeperExempt\":false,\"onLeaveCharged\":true}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        putJson(manager, url, "{\"goalkeeperExempt\":false,\"onLeaveCharged\":true,\"midMonthEntry\":\"QUALQUER\"}")
                .andExpect(status().isBadRequest());
        putJson(manager, url, "{\"onLeaveCharged\":true,\"midMonthEntry\":\"FULL\"}")
                .andExpect(status().isBadRequest());

        getAs(manager, url).andExpect(jsonPath("$.goalkeeperExempt").value(true));
    }

    // ---------- mensalidade ----------

    @Test
    void monthlyFeeStartsAndIsAdjustedOnwardsAndPersisted() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        String url = tenant.path("/monthly-fee");

        getAs(ordinary, url)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentFee").doesNotExist())
                .andExpect(jsonPath("$.history.length()").value(0));

        putJson(manager, url, "{\"effectiveFrom\":\"2026-09\",\"amount\":70.00}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentFee").value(70.0))
                .andExpect(jsonPath("$.history.length()").value(1));

        putJson(manager, url, "{\"effectiveFrom\":\"" + IN_3 + "\",\"amount\":90.00}")
                .andExpect(jsonPath("$.history.length()").value(2));

        // reajuste "dali para frente": substitui o preço futuro mais distante
        putJson(manager, url, "{\"effectiveFrom\":\"" + IN_2 + "\",\"amount\":80.00}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentFee").value(70.0))
                .andExpect(jsonPath("$.history.length()").value(2))
                .andExpect(jsonPath("$.history[1].effectiveFrom").value(IN_2))
                .andExpect(jsonPath("$.history[1].amount").value(80.0));

        getAs(ordinary, url)
                .andExpect(jsonPath("$.history.length()").value(2))
                .andExpect(jsonPath("$.history[1].effectiveFrom").value(IN_2));
    }

    @Test
    void monthlyFeeWithoutStartMonthStartsInTheCurrentMonth() throws Exception {
        Tenant tenant = newTenant();

        putJson(login(tenant.managerEmail()), tenant.path("/monthly-fee"), "{\"amount\":70}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentFee").value(70.0))
                .andExpect(jsonPath("$.history[0].effectiveFrom").value(NOW));
    }

    @Test
    void monthlyFeeIsPerGroupAndInvalidValuesAre400() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        putJson(manager, tenant.path("/monthly-fee"), "{\"amount\":70}").andExpect(status().isOk());

        getAs(login(other.managerEmail()), other.path("/monthly-fee"))
                .andExpect(jsonPath("$.currentFee").doesNotExist());

        putJson(manager, tenant.path("/monthly-fee"), "{\"amount\":0}").andExpect(status().isBadRequest());
        putJson(manager, tenant.path("/monthly-fee"), "{}").andExpect(status().isBadRequest());
        putJson(manager, tenant.path("/monthly-fee"), "{\"effectiveFrom\":\"2027-1\",\"amount\":70}")
                .andExpect(status().isBadRequest());
        getAs(manager, tenant.path("/monthly-fee")).andExpect(jsonPath("$.history.length()").value(1));
    }

    // ---------- acréscimos ----------

    @Test
    void surchargeLifecycleCreateAdjustAndDeactivate() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        String url = tenant.path("/surcharges");

        String id = createdId(manager, url, surchargeBody("Confraternizacao"));
        getAs(ordinary, url + "/" + id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Confraternizacao"))
                .andExpect(jsonPath("$.recurring").value(true))
                .andExpect(jsonPath("$.firstMonth").value(NOW))
                .andExpect(jsonPath("$.currentAmount").value(10.0))
                .andExpect(jsonPath("$.inactiveFrom").doesNotExist())
                .andExpect(jsonPath("$.exemptMembers.length()").value(0));

        putJson(manager, url + "/" + id + "/amount", "{\"effectiveFrom\":\"" + IN_2 + "\",\"amount\":12.50}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentAmount").value(10.0))
                .andExpect(jsonPath("$.amountHistory.length()").value(2))
                .andExpect(jsonPath("$.amountHistory[1].effectiveFrom").value(IN_2));

        postJson(manager, url + "/" + id + "/deactivate", "{\"fromMonth\":\"" + IN_3 + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inactiveFrom").value(IN_3));

        getAs(ordinary, url)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].inactiveFrom").value(IN_3))
                .andExpect(jsonPath("$[0].amountHistory.length()").value(2));
    }

    @Test
    void oneOffSurchargeCanBeCreated() throws Exception {
        Tenant tenant = newTenant();

        postJson(login(tenant.managerEmail()), tenant.path("/surcharges"),
                "{\"name\":\"Churrasco\",\"amount\":10.00,\"firstMonth\":\"" + NOW + "\",\"recurring\":false}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recurring").value(false))
                .andExpect(jsonPath("$.currentAmount").value(10.0));
    }

    @Test
    void surchargeExemptionIsAddedAndRemoved() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String url = tenant.path("/surcharges");
        String id = createdId(manager, url, surchargeBody("Churrasco"));
        UUID member = UUID.randomUUID();

        postJson(manager, url + "/" + id + "/exemptions",
                "{\"memberId\":\"" + member + "\",\"action\":\"EXEMPT\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exemptMembers.length()").value(1))
                .andExpect(jsonPath("$.exemptMembers[0]").value(member.toString()));
        getAs(manager, url + "/" + id).andExpect(jsonPath("$.exemptMembers.length()").value(1));

        postJson(manager, url + "/" + id + "/exemptions",
                "{\"memberId\":\"" + member + "\",\"action\":\"REMOVE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.exemptMembers.length()").value(0));
        getAs(manager, url + "/" + id).andExpect(jsonPath("$.exemptMembers.length()").value(0));
    }

    @Test
    void unknownOrForeignSurchargeIs404AndInvalidInputIs400() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        String id = createdId(login(tenant.managerEmail()), tenant.path("/surcharges"), surchargeBody("Churrasco"));
        MockHttpSession otherManager = login(other.managerEmail());
        String otherUrl = other.path("/surcharges");

        getAs(otherManager, otherUrl + "/" + id)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SURCHARGE_NOT_FOUND"));
        getAs(otherManager, otherUrl + "/" + UUID.randomUUID()).andExpect(status().isNotFound());
        putJson(otherManager, otherUrl + "/" + id + "/amount",
                "{\"effectiveFrom\":\"" + IN_2 + "\",\"amount\":99}")
                .andExpect(status().isNotFound());
        postJson(otherManager, otherUrl + "/" + id + "/deactivate", "{\"fromMonth\":\"" + IN_3 + "\"}")
                .andExpect(status().isNotFound());

        postJson(otherManager, otherUrl, "{\"name\":\" \",\"amount\":10,\"firstMonth\":\"" + NOW + "\",\"recurring\":true}")
                .andExpect(status().isBadRequest());
        postJson(otherManager, otherUrl, "{\"name\":\"Churrasco\",\"amount\":10,\"firstMonth\":\"" + NOW + "\"}")
                .andExpect(status().isBadRequest());
        postJson(otherManager, otherUrl + "/" + id + "/exemptions", "{\"action\":\"EXEMPT\"}")
                .andExpect(status().isBadRequest());
        getAs(otherManager, otherUrl).andExpect(jsonPath("$.length()").value(0));

        getAs(login(tenant.managerEmail()), tenant.path("/surcharges/" + id))
                .andExpect(jsonPath("$.amountHistory.length()").value(1));
    }

    // ---------- isenções da mensalidade ----------

    @Test
    void feeExemptionIsGrantedAndEnded() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        String url = tenant.path("/fee-exemptions");
        UUID member = UUID.randomUUID();

        String id = createdId(manager, url, grantBody(member));
        getAs(ordinary, url)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].memberId").value(member.toString()))
                .andExpect(jsonPath("$[0].from").value(NOW))
                .andExpect(jsonPath("$[0].until").doesNotExist())
                .andExpect(jsonPath("$[0].reason").value("Goleiro"));

        putJson(manager, url + "/" + id + "/end", "{\"until\":\"" + IN_3 + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.until").value(IN_3));
        getAs(ordinary, url).andExpect(jsonPath("$[0].until").value(IN_3));
    }

    @Test
    void feeExemptionListCanBeFilteredByMember() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String url = tenant.path("/fee-exemptions");
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        createdId(manager, url, grantBody(first));
        createdId(manager, url, grantBody(second));

        getAs(manager, url).andExpect(jsonPath("$.length()").value(2));
        getAs(manager, url + "?memberId=" + first)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].memberId").value(first.toString()));
        getAs(manager, url + "?memberId=nao-e-um-uuid").andExpect(status().isBadRequest());
    }

    @Test
    void feeExemptionInvalidInputAndUnknownIdAreRejected() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String url = tenant.path("/fee-exemptions");
        String id = createdId(manager, url, grantBody(UUID.randomUUID()));

        postJson(manager, url, "{\"from\":\"" + NOW + "\"}").andExpect(status().isBadRequest());
        postJson(manager, url, "{\"memberId\":\"" + UUID.randomUUID() + "\",\"from\":\"2027-13\"}")
                .andExpect(status().isBadRequest());
        putJson(manager, url + "/" + id + "/end", "{}").andExpect(status().isBadRequest());

        MockHttpSession otherManager = login(other.managerEmail());
        putJson(otherManager, other.path("/fee-exemptions/" + id + "/end"), "{\"until\":\"" + IN_3 + "\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FEE_EXEMPTION_NOT_FOUND"));
        getAs(otherManager, other.path("/fee-exemptions")).andExpect(jsonPath("$.length()").value(0));

        getAs(manager, url).andExpect(jsonPath("$.length()").value(1));
    }

    // ---------- autorização e isolamento ----------

    @Test
    void ordinaryMemberCannotWriteAnyPlanResource() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession ordinary = login(tenant.memberEmail());

        putJson(ordinary, tenant.path("/fee-policy"),
                "{\"goalkeeperExempt\":false,\"onLeaveCharged\":true,\"midMonthEntry\":\"FULL\"}")
                .andExpect(status().isForbidden());
        putJson(ordinary, tenant.path("/monthly-fee"), "{\"amount\":70}").andExpect(status().isForbidden());
        postJson(ordinary, tenant.path("/surcharges"), surchargeBody("Churrasco")).andExpect(status().isForbidden());
        postJson(ordinary, tenant.path("/fee-exemptions"), grantBody(UUID.randomUUID()))
                .andExpect(status().isForbidden());

        getAs(ordinary, tenant.path("/monthly-fee")).andExpect(jsonPath("$.history.length()").value(0));
        getAs(ordinary, tenant.path("/surcharges")).andExpect(jsonPath("$.length()").value(0));
        getAs(ordinary, tenant.path("/fee-exemptions")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void managerOfAnotherGroupAndAnonymousUsersAreKeptOutOfEveryPlanEndpoint() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession intruder = login(other.managerEmail());
        String[] urls = {"/fee-policy", "/monthly-fee", "/surcharges", "/fee-exemptions"};

        for (String suffix : urls) {
            getAs(intruder, tenant.path(suffix))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(tenant.path(suffix)))
                    .andExpect(status().isUnauthorized());
        }
        putJson(intruder, tenant.path("/monthly-fee"), "{\"amount\":1}").andExpect(status().isForbidden());

        getAs(login(tenant.managerEmail()), tenant.path("/monthly-fee"))
                .andExpect(jsonPath("$.history.length()").value(0));
    }
}
