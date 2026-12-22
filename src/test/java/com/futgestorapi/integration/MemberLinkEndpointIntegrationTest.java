package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.PhoneNumber;
import com.futgestorapi.shared.domain.model.GroupId;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MemberLinkEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;

    private Member newMember(Tenant tenant, String name) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, new PhoneNumber("98991234567"), MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), "Paga no dia 5"));
    }

    private String invitationBody(String email, UUID memberId) {
        return "{\"email\":\"" + email + "\",\"fullName\":\"Convidado\",\"role\":\"MEMBER\",\"memberId\":\""
                + memberId + "\"}";
    }

    private String newEmail() {
        return "convidado-" + UUID.randomUUID().toString().substring(0, 8) + "@web.test";
    }

    /**
     * Gestor convida, a pessoa aceita e define a senha. Devolve o e-mail da conta criada.
     */
    private String inviteAndAccept(MockHttpSession manager, Tenant tenant, Member member) throws Exception {
        String email = newEmail();
        String json = postJson(manager, tenant.path("/invitations"), invitationBody(email, member.id().value()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String token = JsonPath.read(json, "$.token");

        mvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isNoContent());
        return email;
    }

    @Test
    void ordinaryMembersDoNotSeePhoneOrNotesButTheManagerDoes() throws Exception {
        Tenant tenant = newTenant();
        Member member = newMember(tenant, "Ana Souza");
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        String id = member.id().value().toString();

        getAs(manager, tenant.path("/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].phone").value("98991234567"))
                .andExpect(jsonPath("$[0].notes").value("Paga no dia 5"));

        getAs(ordinary, tenant.path("/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fullName").value("Ana Souza"))
                .andExpect(jsonPath("$[0].phone").doesNotExist())
                .andExpect(jsonPath("$[0].notes").doesNotExist());

        getAs(ordinary, tenant.path("/members/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andExpect(jsonPath("$.notes").doesNotExist());
    }

    @Test
    void invitedPersonTakesOverTheMemberRecordAndSeesItAtMembersMe() throws Exception {
        Tenant tenant = newTenant();
        Member member = newMember(tenant, "Ana Souza");
        MockHttpSession manager = login(tenant.managerEmail());

        String email = inviteAndAccept(manager, tenant, member);

        MockHttpSession invited = login(email);
        getAs(invited, tenant.path("/members/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(member.id().value().toString()))
                .andExpect(jsonPath("$.fullName").value("Ana Souza"))
                .andExpect(jsonPath("$.hasLogin").value(true))
                .andExpect(jsonPath("$.phone").value("98991234567"))
                .andExpect(jsonPath("$.notes").doesNotExist());

        getAs(manager, tenant.path("/members/" + member.id().value()))
                .andExpect(jsonPath("$.hasLogin").value(true));
    }

    @Test
    void aMemberRecordThatAlreadyHasALoginCannotBeInvitedAgain() throws Exception {
        Tenant tenant = newTenant();
        Member member = newMember(tenant, "Ana Souza");
        MockHttpSession manager = login(tenant.managerEmail());
        inviteAndAccept(manager, tenant, member);

        postJson(manager, tenant.path("/invitations"), invitationBody(newEmail(), member.id().value()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBER_ALREADY_LINKED"));
    }

    @Test
    void aMemberRecordFromAnotherGroupIsNotFound() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        Member foreign = newMember(other, "Bruno Lima");
        MockHttpSession manager = login(tenant.managerEmail());

        postJson(manager, tenant.path("/invitations"), invitationBody(newEmail(), foreign.id().value()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
    }

    @Test
    void anAccountWithoutAMemberRecordGets404AtMembersMe() throws Exception {
        Tenant tenant = newTenant();

        getAs(login(tenant.memberEmail()), tenant.path("/members/me"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_LINKED"));
    }

    @Test
    void anOrdinaryMemberCannotInviteEvenWithAMemberId() throws Exception {
        Tenant tenant = newTenant();
        Member member = newMember(tenant, "Ana Souza");

        postJson(login(tenant.memberEmail()), tenant.path("/invitations"),
                invitationBody(newEmail(), member.id().value()))
                .andExpect(status().isForbidden());
    }
}
