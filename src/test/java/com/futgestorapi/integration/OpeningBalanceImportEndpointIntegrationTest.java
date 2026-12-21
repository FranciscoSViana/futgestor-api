package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OpeningBalanceImportEndpointIntegrationTest extends EndpointTestSupport {

    private static final String CUTOFF = "2027-01-01";
    private static final String HEADER = "id;nome;tipo;valor;observacao";

    @Autowired
    private SaveMemberPort saveMemberPort;

    private Member newMember(Tenant tenant, String name) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null));
    }

    private static byte[] csv(String... lines) {
        return String.join("\n", lines).getBytes(StandardCharsets.UTF_8);
    }

    private ResultActions upload(
            MockHttpSession session, Tenant tenant, byte[] content, boolean confirm, String expectedSha)
            throws Exception {
        var request = multipart(tenant.path("/billing/opening-balances/import"))
                .file(new MockMultipartFile("file", "saldos.csv", "text/csv", content))
                .param("cutoffDate", CUTOFF)
                .param("confirm", String.valueOf(confirm))
                .session(session)
                .with(csrf());
        if (expectedSha != null) {
            request.param("expectedSha256", expectedSha);
        }
        return mvc.perform(request);
    }

    private String body(ResultActions actions) throws Exception {
        return actions.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private ResultActions statement(MockHttpSession manager, Tenant tenant, Member member) throws Exception {
        return getAs(manager, tenant.path("/billing/members/" + member.id().value() + "/statement"));
    }

    @Test
    void previewSummarizesTheFileWithoutWritingAnything() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member debtor = newMember(tenant, "Devedor");
        Member creditor = newMember(tenant, "Credor");
        Member untouched = newMember(tenant, "Sem Saldo");
        byte[] file = csv(HEADER,
                debtor.id().value() + ";Devedor;DIVIDA;150,50;",
                creditor.id().value() + ";Credor;CREDITO;80,00;",
                untouched.id().value() + ";Sem Saldo;;;");

        upload(manager, tenant, file, false, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.confirmed").value(false))
                .andExpect(jsonPath("$.rows").value(2))
                .andExpect(jsonPath("$.skipped").value(1))
                .andExpect(jsonPath("$.debtCount").value(1))
                .andExpect(jsonPath("$.creditCount").value(1))
                .andExpect(jsonPath("$.totalDebt").value(150.5))
                .andExpect(jsonPath("$.totalCredit").value(80.0))
                .andExpect(jsonPath("$.fileSha256").isNotEmpty())
                .andExpect(jsonPath("$.errors.length()").value(0));

        statement(manager, tenant, debtor).andExpect(jsonPath("$.charges.length()").value(0));
        statement(manager, tenant, creditor).andExpect(jsonPath("$.creditBalance").value(0.0));
    }

    @Test
    void confirmWritesEverythingAndAGroupCannotBeImportedTwice() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member debtor = newMember(tenant, "Devedor");
        Member creditor = newMember(tenant, "Credor");
        byte[] file = csv(HEADER,
                debtor.id().value() + ";Devedor;DIVIDA;150,50;",
                creditor.id().value() + ";Credor;CREDITO;80,00;");

        String sha = JsonPath.read(body(upload(manager, tenant, file, false, null)), "$.fileSha256");
        upload(manager, tenant, file, true, sha)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmed").value(true));

        statement(manager, tenant, debtor)
                .andExpect(jsonPath("$.totalCharged").value(150.5))
                .andExpect(jsonPath("$.totalOutstanding").value(150.5));
        statement(manager, tenant, creditor).andExpect(jsonPath("$.creditBalance").value(80.0));

        upload(manager, tenant, file, true, sha)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.confirmed").value(false))
                .andExpect(jsonPath("$.errors[0].code").value("OPENING_BALANCE_ALREADY_SET"));
    }

    @Test
    void oneBadLineBlocksTheWholeFile() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member good = newMember(tenant, "Bom");
        Member bad = newMember(tenant, "Ruim");
        byte[] file = csv(HEADER,
                good.id().value() + ";Bom;DIVIDA;50,00;",
                bad.id().value() + ";Ruim;XYZ;10,00;",
                "aaaaaaaa-0000-0000-0000-000000000000;Intruso;CREDITO;10,00;");

        String json = body(upload(manager, tenant, file, false, null)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.valid").value(false))
                .andExpect(jsonPath("$.errors[0].line").value(3))
                .andExpect(jsonPath("$.errors[0].code").value("CSV_INVALID_TYPE"))
                .andExpect(jsonPath("$.errors[1].line").value(4))
                .andExpect(jsonPath("$.errors[1].code").value("MEMBER_NOT_IN_GROUP")));

        String sha = JsonPath.read(json, "$.fileSha256");
        upload(manager, tenant, file, true, sha)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.confirmed").value(false));
        statement(manager, tenant, good).andExpect(jsonPath("$.charges.length()").value(0));
    }

    @Test
    void confirmRequiresExactlyTheFileThatWasPreviewed() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newMember(tenant, "Fulano");
        byte[] previewed = csv(HEADER, member.id().value() + ";Fulano;DIVIDA;10,00;");
        byte[] edited = csv(HEADER, member.id().value() + ";Fulano;DIVIDA;999,00;");

        String sha = JsonPath.read(body(upload(manager, tenant, previewed, false, null)), "$.fileSha256");

        upload(manager, tenant, edited, true, sha)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("IMPORT_FILE_CHANGED"));
        upload(manager, tenant, previewed, true, null)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("IMPORT_FILE_CHANGED"));
        statement(manager, tenant, member).andExpect(jsonPath("$.charges.length()").value(0));
    }

    @Test
    void excelFilesInWindows1252AreAccepted() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member member = newMember(tenant, "José");
        byte[] file = String.join("\n", HEADER, member.id().value() + ";José;DÍVIDA;10,00;Ação de saldo")
                .getBytes(Charset.forName("windows-1252"));

        upload(manager, tenant, file, false, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.rows").value(1));
    }

    @Test
    void invalidHeaderIsReported() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        upload(manager, tenant, csv("membro;valor", "x;1"), false, null)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.errors[0].code").value("CSV_INVALID_HEADER"));
    }

    @Test
    void onlyTheManagerOfTheGroupCanImport() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession ordinary = login(tenant.memberEmail());
        MockHttpSession intruder = login(other.managerEmail());
        byte[] file = csv(HEADER);

        upload(ordinary, tenant, file, false, null).andExpect(status().isForbidden());
        upload(intruder, tenant, file, false, null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
    }
}
