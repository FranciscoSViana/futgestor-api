package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.UserIdLookup; // NOVO
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BillingEndpointIntegrationTest extends EndpointTestSupport {

    private static final String MONTH = "2027-01";

    @Autowired
    private SaveMemberPort saveMemberPort;

    @Autowired
    private UserIdLookup userIdLookup; // NOVO

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Member newOutfieldMember(Tenant tenant) {
        return newOutfieldMember(tenant, "Jogador de Linha"); // NOVO
    }

    private Member newOutfieldMember(Tenant tenant, String name) { // NOVO
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null));
    }

    /**
     * Cadastro já vinculado à conta de login informada, como fica depois de aceitar um convite.
     */
    private Member newLinkedMember(Tenant tenant, String name, String accountEmail) { // NOVO
        Member member = newOutfieldMember(tenant, name);
        UUID userId = userIdLookup.findUserId(accountEmail).orElseThrow();
        return saveMemberPort.save(member.linkToUser(userId));
    }

    private void setMonthlyFee(MockHttpSession manager, Tenant tenant, String amount) throws Exception {
        putJson(manager, tenant.path("/monthly-fee"),
                "{\"effectiveFrom\":\"" + MONTH + "\",\"amount\":" + amount + "}")
                .andExpect(status().isOk());
    }

    private static String billing(Tenant tenant, String suffix) {
        return tenant.path("/billing" + suffix);
    }

    // ---------- fluxo completo ----------

    @Test
    void managerGeneratesAndSeesTheChargesWhileAnUnlinkedMemberSeesNone() throws Exception { // NOVO: renomeado
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        Member member = newOutfieldMember(tenant);
        setMonthlyFee(manager, tenant, "60.00");

        postJson(manager, billing(tenant, "/months/" + MONTH + "/generate"), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value(MONTH))
                .andExpect(jsonPath("$.created").value(1))
                .andExpect(jsonPath("$.alreadyIssued").value(0))
                .andExpect(jsonPath("$.totalCreated").value(60.0));

        getAs(manager, billing(tenant, "/months/" + MONTH + "/charges")) // NOVO: quem vê tudo é o gestor
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].memberId").value(member.id().value().toString()))
                .andExpect(jsonPath("$[0].month").value(MONTH))
                .andExpect(jsonPath("$[0].total").value(60.0))
                .andExpect(jsonPath("$[0].paidAmount").value(0.0))
                .andExpect(jsonPath("$[0].outstanding").value(60.0))
                .andExpect(jsonPath("$[0].lines.length()").value(1))
                .andExpect(jsonPath("$[0].lines[0].kind").value("MONTHLY_FEE"))
                .andExpect(jsonPath("$[0].adjustsChargeId").doesNotExist());

        getAs(ordinary, billing(tenant, "/months/" + MONTH + "/charges")) // NOVO: conta sem cadastro vinculado
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void linkedMemberSeesOnlyHisOwnChargesAndNeverTheOthers() throws Exception { // NOVO
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        Member mine = newLinkedMember(tenant, "Meu Cadastro", tenant.memberEmail());
        newOutfieldMember(tenant, "Outro Jogador");
        setMonthlyFee(manager, tenant, "60.00");
        postJson(manager, billing(tenant, "/months/" + MONTH + "/generate"), "")
                .andExpect(jsonPath("$.created").value(2));

        getAs(manager, billing(tenant, "/months/" + MONTH + "/charges")).andExpect(jsonPath("$.length()").value(2));
        getAs(ordinary, billing(tenant, "/months/" + MONTH + "/charges"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].memberId").value(mine.id().value().toString()));
        getAs(ordinary, billing(tenant, "/months/2027-02/charges"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void linkedMemberReadsHisOwnStatementButNotSomeoneElses() throws Exception { // NOVO
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        Member mine = newLinkedMember(tenant, "Meu Cadastro", tenant.memberEmail());
        Member other = newOutfieldMember(tenant, "Outro Jogador");
        setMonthlyFee(manager, tenant, "60.00");
        postJson(manager, billing(tenant, "/months/" + MONTH + "/generate"), "").andExpect(status().isOk());

        getAs(ordinary, billing(tenant, "/me/statement"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(mine.id().value().toString()))
                .andExpect(jsonPath("$.totalCharged").value(60.0))
                .andExpect(jsonPath("$.totalOutstanding").value(60.0))
                .andExpect(jsonPath("$.charges.length()").value(1));

        getAs(ordinary, billing(tenant, "/members/" + other.id().value() + "/statement"))
                .andExpect(status().isForbidden());
        getAs(ordinary, billing(tenant, "/members/" + mine.id().value() + "/statement"))
                .andExpect(status().isForbidden());
    }

    @Test
    void accountWithoutALinkedMemberGetsNotLinkedOnTheOwnStatement() throws Exception { // NOVO
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());

        getAs(ordinary, billing(tenant, "/me/statement"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_LINKED"));
        getAs(manager, billing(tenant, "/me/statement"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_LINKED"));
        mvc.perform(get(billing(tenant, "/me/statement"))).andExpect(status().isUnauthorized());
    }

    @Test
    void generatingTwiceDoesNotDuplicateCharges() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        newOutfieldMember(tenant);
        setMonthlyFee(manager, tenant, "60.00");
        String url = billing(tenant, "/months/" + MONTH + "/generate");

        postJson(manager, url, "").andExpect(jsonPath("$.created").value(1));
        postJson(manager, url, "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(0))
                .andExpect(jsonPath("$.alreadyIssued").value(1));

        getAs(manager, billing(tenant, "/months/" + MONTH + "/charges")).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void regenerationRecalculatesUnpaidAndChargesTheDifferenceOfPaidOnes() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        newOutfieldMember(tenant);
        setMonthlyFee(manager, tenant, "60.00");
        postJson(manager, billing(tenant, "/months/" + MONTH + "/generate"), "").andExpect(status().isOk());
        String regenerate = billing(tenant, "/months/" + MONTH + "/regenerate");

        // sem pagamento: a cobrança é recalculada
        setMonthlyFee(manager, tenant, "70.00");
        postJson(manager, regenerate, "{\"chargeDifference\":false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recalculated").value(1))
                .andExpect(jsonPath("$.adjustmentsCreated").value(0));
        getAs(manager, billing(tenant, "/months/" + MONTH + "/charges"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].total").value(70.0));

        // paga integralmente; novo reajuste e o gestor escolhe cobrar a diferença
        jdbcTemplate.update("UPDATE charge SET paid_amount = ? WHERE group_id = ?",
                new BigDecimal("70.00"), tenant.groupId());
        setMonthlyFee(manager, tenant, "80.00");
        postJson(manager, regenerate, "{\"chargeDifference\":true,\"adjustmentDueDate\":\"2027-01-25\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adjustmentsCreated").value(1))
                .andExpect(jsonPath("$.totalAdjustments").value(10.0));

        getAs(manager, billing(tenant, "/months/" + MONTH + "/charges"))
                .andExpect(jsonPath("$.length()").value(2));

        // repetir não duplica o ajuste
        postJson(manager, regenerate, "{\"chargeDifference\":true}")
                .andExpect(jsonPath("$.adjustmentsCreated").value(0));
        getAs(manager, billing(tenant, "/months/" + MONTH + "/charges"))
                .andExpect(jsonPath("$.length()").value(2));
    }

    // ---------- tratamento por membro e configuração do grupo ----------

    @Test
    void exemptedMemberGetsNoCharge() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newOutfieldMember(tenant);
        setMonthlyFee(manager, tenant, "60.00");

        putJson(manager, billing(tenant, "/months/" + MONTH + "/members/" + member.id().value() + "/setting"),
                "{\"treatment\":\"EXEMPT\"}")
                .andExpect(status().isNoContent());

        postJson(manager, billing(tenant, "/months/" + MONTH + "/generate"), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(0));
        getAs(manager, billing(tenant, "/months/" + MONTH + "/charges")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void groupDueDayIsUsedByGeneratedCharges() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        newOutfieldMember(tenant);
        setMonthlyFee(manager, tenant, "60.00");

        putJson(manager, billing(tenant, "/settings"), "{\"dueDay\":15}").andExpect(status().isNoContent());
        postJson(manager, billing(tenant, "/months/" + MONTH + "/generate"), "").andExpect(status().isOk());

        getAs(manager, billing(tenant, "/months/" + MONTH + "/charges"))
                .andExpect(jsonPath("$[0].dueDate").value("2027-01-15"));
    }

    @Test
    void memberOutsideTheGroupIsRejectedWith422() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        putJson(manager, billing(tenant, "/months/" + MONTH + "/members/" + UUID.randomUUID() + "/setting"),
                "{\"treatment\":\"FULL\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_IN_GROUP"));
    }

    // ---------- validação ----------

    @Test
    void invalidInputIs400() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newOutfieldMember(tenant);
        String setting = billing(tenant, "/months/" + MONTH + "/members/" + member.id().value() + "/setting");

        putJson(manager, setting, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        putJson(manager, setting, "{\"treatment\":\"FULL\",\"dueDay\":0}").andExpect(status().isBadRequest());
        putJson(manager, setting, "{\"treatment\":\"QUALQUER\"}").andExpect(status().isBadRequest());
        putJson(manager, billing(tenant, "/settings"), "{\"dueDay\":29}").andExpect(status().isBadRequest());
        putJson(manager, billing(tenant, "/settings"), "{}").andExpect(status().isBadRequest());
        postJson(manager, billing(tenant, "/months/" + MONTH + "/regenerate"), "{}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedMonthIsAClientError() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        postJson(manager, billing(tenant, "/months/2027-13/generate"), "").andExpect(status().is4xxClientError());
        getAs(manager, billing(tenant, "/months/lixo/charges")).andExpect(status().is4xxClientError());
    }

    // ---------- autorização e isolamento ----------

    @Test
    void ordinaryMemberCannotWriteAndSeesOnlyHisOwnCharges() throws Exception { // NOVO: renomeado
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        Member member = newOutfieldMember(tenant);
        setMonthlyFee(manager, tenant, "60.00");

        postJson(ordinary, billing(tenant, "/months/" + MONTH + "/generate"), "").andExpect(status().isForbidden());
        postJson(ordinary, billing(tenant, "/months/" + MONTH + "/regenerate"), "{\"chargeDifference\":true}")
                .andExpect(status().isForbidden());
        putJson(ordinary, billing(tenant, "/months/" + MONTH + "/members/" + member.id().value() + "/setting"),
                "{\"treatment\":\"EXEMPT\"}").andExpect(status().isForbidden());
        putJson(ordinary, billing(tenant, "/settings"), "{\"dueDay\":15}").andExpect(status().isForbidden());

        getAs(ordinary, billing(tenant, "/months/" + MONTH + "/charges"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void managerOfAnotherGroupAndAnonymousUsersAreKeptOut() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession intruder = login(other.managerEmail());
        String charges = billing(tenant, "/months/" + MONTH + "/charges");

        getAs(intruder, charges)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
        postJson(intruder, billing(tenant, "/months/" + MONTH + "/generate"), "")
                .andExpect(status().isForbidden());
        putJson(intruder, billing(tenant, "/settings"), "{\"dueDay\":15}").andExpect(status().isForbidden());

        mvc.perform(get(charges)).andExpect(status().isUnauthorized());
    }

    @Test
    void chargesOfOneGroupAreNeverVisibleInAnother() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        newOutfieldMember(tenant);
        setMonthlyFee(manager, tenant, "60.00");
        postJson(manager, billing(tenant, "/months/" + MONTH + "/generate"), "").andExpect(status().isOk());

        getAs(login(other.managerEmail()), billing(other, "/months/" + MONTH + "/charges"))
                .andExpect(jsonPath("$.length()").value(0));
        getAs(manager, billing(tenant, "/months/" + MONTH + "/charges")).andExpect(jsonPath("$.length()").value(1));
    }
}
