package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BillingExportEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;

    private Member newMember(Tenant tenant, String name) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null));
    }

    /**
     * Dívida de saldo inicial: cria uma cobrança em 2026-12 (mês anterior à data de corte).
     */
    private void openingDebt(MockHttpSession manager, Tenant tenant, Member member, String amount) throws Exception {
        postJson(manager, tenant.path("/billing/opening-balances"),
                "{\"memberId\":\"" + member.id().value() + "\",\"type\":\"DEBT\",\"amount\":" + amount
                        + ",\"cutoffDate\":\"2027-01-01\",\"note\":\"saldo\"}")
                .andExpect(status().isCreated());
    }

    private static String statementUrl(Tenant tenant, Member member, String query) {
        return tenant.path("/billing/members/" + member.id().value() + "/statement/export" + query);
    }

    @Test
    void theManagerDownloadsTheMemberStatementAsCsv() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member debtor = newMember(tenant, "Devedor Teste");
        openingDebt(manager, tenant, debtor, "80.00");

        MvcResult result = getAs(manager, statementUrl(tenant, debtor, "?format=csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn();

        String csv = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(csv).startsWith("\uFEFFExtrato do membro;Devedor Teste")
                .contains("Total cobrado;80,00")
                .contains("12/2026");
        assertThat(result.getResponse().getHeader("Content-Disposition"))
                .contains("attachment")
                .contains("extrato-devedor-teste.csv");
    }

    @Test
    void theManagerDownloadsTheMemberStatementAsPdf() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member debtor = newMember(tenant, "Devedor Teste");
        openingDebt(manager, tenant, debtor, "80.00");

        MvcResult result = getAs(manager, statementUrl(tenant, debtor, "?format=pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/pdf"))
                .andReturn();

        assertThat(new String(result.getResponse().getContentAsByteArray(), StandardCharsets.ISO_8859_1))
                .startsWith("%PDF-");
        assertThat(result.getResponse().getHeader("Content-Disposition")).contains("extrato-devedor-teste.pdf");
    }

    @Test
    void theMonthExportListsTheChargesAndDefaultsToCsv() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member debtor = newMember(tenant, "Devedor Teste");
        openingDebt(manager, tenant, debtor, "80.00");

        MvcResult result = getAs(manager, tenant.path("/billing/months/2026-12/export"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn();

        String csv = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(csv).startsWith("\uFEFFCobranças do mês;12/2026")
                .contains("Devedor Teste;")
                .contains("80,00");
        assertThat(result.getResponse().getHeader("Content-Disposition")).contains("cobrancas-2026-12.csv");
    }

    @Test
    void theMonthExportAsPdfWorksEvenForAMonthWithoutCharges() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        MvcResult result = getAs(manager, tenant.path("/billing/months/2030-05/export?format=pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/pdf"))
                .andReturn();

        assertThat(new String(result.getResponse().getContentAsByteArray(), StandardCharsets.ISO_8859_1))
                .startsWith("%PDF-");
    }

    @Test
    void anUnknownFormatIsRejectedWithAClearCode() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        getAs(manager, tenant.path("/billing/months/2026-12/export?format=xml"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("EXPORT_FORMAT_INVALID"));
    }

    @Test
    void onlyTheManagerOfTheGroupCanExport() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession ordinary = login(tenant.memberEmail());
        MockHttpSession intruder = login(other.managerEmail());
        Member member = newMember(tenant, "Qualquer");
        String monthUrl = tenant.path("/billing/months/2026-12/export");
        String statementUrl = statementUrl(tenant, member, "");

        getAs(ordinary, monthUrl).andExpect(status().isForbidden());
        getAs(ordinary, statementUrl).andExpect(status().isForbidden());
        getAs(intruder, monthUrl)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
        mvc.perform(get(monthUrl)).andExpect(status().isUnauthorized());
    }
}
