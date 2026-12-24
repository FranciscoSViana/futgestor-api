package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import com.futgestorapi.shared.domain.model.GroupId;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MemberRoleEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;

    private Member newMember(Tenant tenant, String name) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, null, MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null));
    }

    /**
     * O gestor convida, a pessoa aceita e passa a ter conta ligada ao cadastro. Devolve o e-mail da conta.
     */
    private String giveAccount(MockHttpSession manager, Tenant tenant, Member member) throws Exception {
        String email = "convidado-" + UUID.randomUUID().toString().substring(0, 8) + "@web.test";
        String json = postJson(manager, tenant.path("/invitations"),
                "{\"email\":\"" + email + "\",\"fullName\":\"Convidado\",\"role\":\"MEMBER\",\"memberId\":\""
                        + member.id().value() + "\"}")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String token = JsonPath.read(json, "$.token");
        mvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isNoContent());
        return email;
    }

    private static String body(String role) {
        return "{\"role\":\"" + role + "\"}";
    }

    @Test
    void theManagerPromotesAndDemotesAndTheListReflectsIt() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member ana = newMember(tenant, "Ana Souza");
        String anaEmail = giveAccount(manager, tenant, ana);
        String id = ana.id().value().toString();

        getAs(manager, tenant.path("/members/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].memberId").value(id))
                .andExpect(jsonPath("$[0].role").value("MEMBER"));

        putJson(manager, tenant.path("/members/" + id + "/role"), body("MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MANAGER"));

        // A nova gestora já administra o grupo.
        MockHttpSession anaSession = login(anaEmail);
        getAs(anaSession, tenant.path("/members/roles")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].role").value("MANAGER"));

        putJson(manager, tenant.path("/members/" + id + "/role"), body("MEMBER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MEMBER"));
        getAs(login(anaEmail), tenant.path("/members/roles")).andExpect(status().isForbidden());
    }

    @Test
    void repeatingTheSameRoleIsHarmless() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member ana = newMember(tenant, "Ana Souza");
        giveAccount(manager, tenant, ana);

        putJson(manager, tenant.path("/members/" + ana.id().value() + "/role"), body("MEMBER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MEMBER"));
    }

    @Test
    void aMemberWithoutAccountCannotHaveARole() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member bruno = newMember(tenant, "Bruno Lima");

        putJson(manager, tenant.path("/members/" + bruno.id().value() + "/role"), body("MANAGER"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("MEMBER_WITHOUT_ACCOUNT"));
    }

    @Test
    void anInvalidRoleIsABadRequest() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member ana = newMember(tenant, "Ana Souza");
        giveAccount(manager, tenant, ana);

        putJson(manager, tenant.path("/members/" + ana.id().value() + "/role"), body("DONO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ordinaryMembersAndOtherGroupsCannotChangeRolesOrReadThem() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        MockHttpSession intruder = login(other.managerEmail());
        Member ana = newMember(tenant, "Ana Souza");
        giveAccount(manager, tenant, ana);
        String url = tenant.path("/members/" + ana.id().value() + "/role");

        putJson(ordinary, url, body("MANAGER")).andExpect(status().isForbidden());
        putJson(intruder, url, body("MANAGER")).andExpect(status().isForbidden());
        getAs(ordinary, tenant.path("/members/roles")).andExpect(status().isForbidden());
        getAs(intruder, tenant.path("/members/roles")).andExpect(status().isForbidden());
        getAs(manager, tenant.path("/members/roles")).andExpect(jsonPath("$[0].role").value("MEMBER"));
    }
}
