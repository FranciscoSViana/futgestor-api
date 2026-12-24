package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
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

class EventAgendaEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;

    private Member newMember(Tenant tenant, String name) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, null, MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null));
    }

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

    private static String eventBody(String title, String date) {
        return "{\"type\":\"BARBECUE\",\"title\":\"" + title + "\",\"date\":\"" + date
                + "\",\"location\":\"Sede\",\"notes\":null,\"totalCost\":600.00}";
    }

    @Test
    void anOrdinaryMemberSeesTheUpcomingAgendaWithoutCostsAndWithMyParticipation() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member ana = newMember(tenant, "Ana Souza");
        String anaEmail = giveAccount(manager, tenant, ana);
        String futureId = createdId(manager, tenant.path("/events"), eventBody("Churrasco", "2099-01-23"));
        createdId(manager, tenant.path("/events"), eventBody("Antigo", "2020-01-23"));
        createdId(manager, tenant.path("/events"), eventBody("Mais tarde", "2099-06-01"));
        putJson(manager, tenant.path("/events/" + futureId + "/participants"),
                "{\"participants\":[{\"memberId\":\"" + ana.id().value() + "\"}]}")
                .andExpect(status().isOk());

        getAs(login(anaEmail), tenant.path("/events/agenda"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Churrasco"))
                .andExpect(jsonPath("$[0].participating").value(true))
                .andExpect(jsonPath("$[0].participantCount").value(1))
                .andExpect(jsonPath("$[0].location").value("Sede"))
                .andExpect(jsonPath("$[0].totalCost").doesNotExist())
                .andExpect(jsonPath("$[0].participants").doesNotExist())
                .andExpect(jsonPath("$[1].title").value("Mais tarde"))
                .andExpect(jsonPath("$[1].participating").value(false));
    }

    @Test
    void theManagerAlsoReadsTheAgendaAndTheFullManagementListStaysManagerOnly() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        createdId(manager, tenant.path("/events"), eventBody("Churrasco", "2099-01-23"));

        getAs(manager, tenant.path("/events/agenda"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        getAs(login(tenant.memberEmail()), tenant.path("/events"))
                .andExpect(status().isForbidden());
        getAs(login(tenant.memberEmail()), tenant.path("/events/agenda"))
                .andExpect(status().isOk());
    }

    @Test
    void anotherGroupMemberCannotReadTheAgenda() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        getAs(login(other.memberEmail()), tenant.path("/events/agenda"))
                .andExpect(status().isForbidden());
    }
}
