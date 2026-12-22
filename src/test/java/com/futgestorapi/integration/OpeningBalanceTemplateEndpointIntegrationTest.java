package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OpeningBalanceTemplateEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;

    private Member newMember(Tenant tenant, String name) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null));
    }

    private static String templateUrl(Tenant tenant) {
        return tenant.path("/billing/opening-balances/template");
    }

    @Test
    void theManagerDownloadsTheGroupMembersAsACsvFile() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member bruno = newMember(tenant, "Bruno Lima");
        Member alvaro = newMember(tenant, "Álvaro Souza");

        MvcResult result = getAs(manager, templateUrl(tenant))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn();

        String csv = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(csv)
                .startsWith("\uFEFFid;nome;tipo;valor;observacao")
                .contains(alvaro.id().value() + ";Álvaro Souza;;;")
                .contains(bruno.id().value() + ";Bruno Lima;;;");
        assertThat(csv.indexOf("Álvaro")).isLessThan(csv.indexOf("Bruno"));
        assertThat(result.getResponse().getHeader("Content-Disposition"))
                .contains("attachment")
                .contains("saldo-inicial-modelo.csv");
    }

    @Test
    void aFilledTemplateIsAcceptedByTheImportPreview() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member debtor = newMember(tenant, "Devedor");
        newMember(tenant, "Sem Saldo");

        String template = getAs(manager, templateUrl(tenant))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String filled = template.replace(
                debtor.id().value() + ";Devedor;;;", debtor.id().value() + ";Devedor;DIVIDA;50,00;");
        assertThat(filled).isNotEqualTo(template);

        mvc.perform(multipart(tenant.path("/billing/opening-balances/import"))
                        .file(new MockMultipartFile("file", "saldos.csv", "text/csv",
                                filled.getBytes(StandardCharsets.UTF_8)))
                        .param("cutoffDate", "2027-01-01")
                        .param("confirm", "false")
                        .session(manager)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.rows").value(1))
                .andExpect(jsonPath("$.debtCount").value(1))
                .andExpect(jsonPath("$.totalDebt").value(50.0));
    }

    @Test
    void onlyTheManagerOfTheGroupCanDownloadTheTemplate() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession ordinary = login(tenant.memberEmail());
        MockHttpSession intruder = login(other.managerEmail());

        getAs(ordinary, templateUrl(tenant)).andExpect(status().isForbidden());
        getAs(intruder, templateUrl(tenant))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
        mvc.perform(get(templateUrl(tenant))).andExpect(status().isUnauthorized());
    }
}
