package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.PhoneNumber;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MemberPrivacyEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;

    @Autowired
    private JdbcTemplate jdbc;

    private Member newMember(Tenant tenant, String name, PhoneNumber phone) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, phone, MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), "obs"));
    }

    private UUID newInvitation(Tenant tenant, Member member) {
        UUID id = UUID.randomUUID();
        String tokenHash = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        jdbc.update(
                "INSERT INTO invitation (id, group_id, email, full_name, role, token_hash, created_at, expires_at, status, member_id)"
                        + " VALUES (?, ?, ?, ?, 'MEMBER', ?, now(), now() + interval '7 days', 'PENDING', ?)",
                id, tenant.groupId(), "ana.convite@web.test", member.fullName(), tokenHash, member.id().value());
        return id;
    }

    private static String confirm(String name) {
        return "{\"confirmName\":\"" + name + "\"}";
    }

    @Test
    void exportingReturnsThePersonalDataAndLeavesATrail() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member ana = newMember(tenant, "Ana Souza", new PhoneNumber("86999998888"));
        newInvitation(tenant, ana);
        String id = ana.id().value().toString();
        putJson(manager, tenant.path("/members/" + id + "/collection-consent"), "{\"whatsapp\":true}")
                .andExpect(status().isOk());

        getAs(manager, tenant.path("/members/" + id + "/personal-data"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(id))
                .andExpect(jsonPath("$.fullName").value("Ana Souza"))
                .andExpect(jsonPath("$.phone").value("86999998888"))
                .andExpect(jsonPath("$.notes").value("obs"))
                .andExpect(jsonPath("$.anonymized").value(false))
                .andExpect(jsonPath("$.whatsappCollectionConsent").value(true))
                .andExpect(jsonPath("$.invitations.length()").value(1))
                .andExpect(jsonPath("$.invitations[0].email").value("ana.convite@web.test"));

        getAs(manager, tenant.path("/members/privacy-audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].action").value("EXPORT"))
                .andExpect(jsonPath("$[0].memberName").value("Ana Souza"))
                .andExpect(jsonPath("$[0].performedBy").value(tenant.managerEmail()));
    }

    @Test
    void anonymizingErasesThePersonEverywhereAndKeepsTheRecordOfTheAction() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member ana = newMember(tenant, "Ana Souza", new PhoneNumber("86999998888"));
        UUID invitationId = newInvitation(tenant, ana);
        String id = ana.id().value().toString();
        putJson(manager, tenant.path("/members/" + id + "/collection-consent"), "{\"whatsapp\":true}")
                .andExpect(status().isOk());

        postJson(manager, tenant.path("/members/" + id + "/anonymize"), confirm("ana souza"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(id));

        getAs(manager, tenant.path("/members/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Membro anonimizado"))
                .andExpect(jsonPath("$.status").value("INACTIVE"))
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andExpect(jsonPath("$.notes").doesNotExist());
        getAs(manager, tenant.path("/members/collection-consents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        Map<String, Object> invitation = jdbc.queryForMap(
                "SELECT email, full_name, status FROM invitation WHERE id = ?", invitationId);
        assertThat((String) invitation.get("email")).startsWith("anonimizado-").endsWith("@anonimizado.invalid");
        assertThat(invitation.get("full_name")).isEqualTo("Membro anonimizado");
        assertThat(invitation.get("status")).isEqualTo("REVOKED");

        getAs(manager, tenant.path("/members/privacy-audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].action").value("ANONYMIZE"))
                .andExpect(jsonPath("$[0].memberName").value("Membro anonimizado"));
    }

    @Test
    void aWrongNameChangesNothing() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member ana = newMember(tenant, "Ana Souza", new PhoneNumber("86999998888"));
        String id = ana.id().value().toString();

        postJson(manager, tenant.path("/members/" + id + "/anonymize"), confirm("Outra Pessoa"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ANONYMIZE_CONFIRMATION_MISMATCH"));
        postJson(manager, tenant.path("/members/" + id + "/anonymize"), "{}")
                .andExpect(status().isBadRequest());

        getAs(manager, tenant.path("/members/" + id))
                .andExpect(jsonPath("$.fullName").value("Ana Souza"));
    }

    @Test
    void aMemberCannotBeAnonymizedTwice() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member ana = newMember(tenant, "Ana Souza", null);
        String id = ana.id().value().toString();

        postJson(manager, tenant.path("/members/" + id + "/anonymize"), confirm("Ana Souza")).andExpect(status().isOk());
        postJson(manager, tenant.path("/members/" + id + "/anonymize"), confirm("Ana Souza"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBER_ALREADY_ANONYMIZED"));
    }

    @Test
    void aMemberOfAnotherGroupIsNotFound() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member stranger = newMember(other, "Outro Grupo", null);
        String id = stranger.id().value().toString();

        getAs(manager, tenant.path("/members/" + id + "/personal-data")).andExpect(status().isNotFound());
        postJson(manager, tenant.path("/members/" + id + "/anonymize"), confirm("Outro Grupo"))
                .andExpect(status().isNotFound());
    }

    @Test
    void anOrdinaryMemberCannotUseAnyOfIt() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession member = login(tenant.memberEmail());
        Member ana = newMember(tenant, "Ana Souza", null);
        String id = ana.id().value().toString();

        getAs(member, tenant.path("/members/" + id + "/personal-data")).andExpect(status().isForbidden());
        postJson(member, tenant.path("/members/" + id + "/anonymize"), confirm("Ana Souza"))
                .andExpect(status().isForbidden());
        getAs(member, tenant.path("/members/privacy-audit")).andExpect(status().isForbidden());
    }
}
