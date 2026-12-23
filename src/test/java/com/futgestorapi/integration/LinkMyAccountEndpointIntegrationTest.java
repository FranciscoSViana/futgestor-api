package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;

import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LinkMyAccountEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;

    @Autowired
    private JdbcTemplate jdbc; // NOVO

    private Member newMember(Tenant tenant, String name) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null));
    }

    private String linkMe(Tenant tenant, Member member) {
        return tenant.path("/members/" + member.id().value() + "/link-me");
    }

    @Test
    void managerLinksHisOwnAccountAndThenHasAMemberProfile() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member me = newMember(tenant, "Francisco");

        getAs(manager, tenant.path("/members/me"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_LINKED"));

        postJson(manager, linkMe(tenant, me), "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasLogin").value(true));

        getAs(manager, tenant.path("/members/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Francisco"));
    }

    @Test
    void repeatingTheSameLinkIsAccepted() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member me = newMember(tenant, "Francisco");

        postJson(manager, linkMe(tenant, me), "{}").andExpect(status().isOk());
        postJson(manager, linkMe(tenant, me), "{}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasLogin").value(true));
    }

    @Test
    void accountAlreadyLinkedToAnotherMemberIsRefused() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member first = newMember(tenant, "Francisco");
        Member second = newMember(tenant, "Outro");

        postJson(manager, linkMe(tenant, first), "{}").andExpect(status().isOk());
        postJson(manager, linkMe(tenant, second), "{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACCOUNT_ALREADY_LINKED"));
    }

    @Test
    void memberThatBelongsToAnotherAccountIsRefused() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member shared = newMember(tenant, "Francisco");
        // o cadastro já pertence à conta do membro comum do grupo (usuário real, por causa da FK) // NOVO
        UUID otherUserId = jdbc.queryForObject( // NOVO
                "SELECT id FROM app_user WHERE email = ?", UUID.class, tenant.memberEmail()); // NOVO
        saveMemberPort.save(shared.linkToUser(otherUserId)); // NOVO

        postJson(manager, linkMe(tenant, shared), "{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBER_ALREADY_LINKED"));
    }

    @Test
    void ordinaryMemberCannotLinkAnything() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession ordinary = login(tenant.memberEmail());
        Member someone = newMember(tenant, "Francisco");

        postJson(ordinary, linkMe(tenant, someone), "{}").andExpect(status().isForbidden());
    }

    @Test
    void unknownMemberIsNotFound() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        postJson(manager, tenant.path("/members/" + java.util.UUID.randomUUID() + "/link-me"), "{}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
    }
}
