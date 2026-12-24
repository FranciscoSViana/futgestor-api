package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EventDeleteEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;

    private ResultActions deleteAs(MockHttpSession session, String url) throws Exception {
        return mvc.perform(delete(url).session(session).with(csrf()));
    }

    private String newEvent(MockHttpSession manager, Tenant tenant) throws Exception {
        return createdId(manager, tenant.path("/events"),
                "{\"type\":\"BARBECUE\",\"title\":\"Churrasco\",\"date\":\"2027-01-23\",\"totalCost\":600.00}");
    }

    private void addParticipant(MockHttpSession manager, Tenant tenant, String eventId) throws Exception {
        Member ana = saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), "Ana Souza", null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null));
        putJson(manager, tenant.path("/events/" + eventId + "/participants"),
                "{\"participants\":[{\"memberId\":\"" + ana.id().value() + "\"}]}").andExpect(status().isOk());
    }

    @Test
    void anEventWithoutChargesIsDeletedTogetherWithItsParticipants() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = newEvent(manager, tenant);
        addParticipant(manager, tenant, id);

        deleteAs(manager, tenant.path("/events/" + id)).andExpect(status().isNoContent());

        getAs(manager, tenant.path("/events/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));
    }

    @Test
    void anEventThatAlreadyGeneratedChargesCannotBeDeleted() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = newEvent(manager, tenant);
        addParticipant(manager, tenant, id);
        postJson(manager, tenant.path("/events/" + id + "/charges"), "{}").andExpect(status().isCreated());

        deleteAs(manager, tenant.path("/events/" + id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EVENT_HAS_CHARGES"));

        getAs(manager, tenant.path("/events/" + id)).andExpect(status().isOk());
    }

    @Test
    void ordinaryMembersAndOtherGroupsCannotDelete() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        MockHttpSession intruder = login(other.managerEmail());
        String id = newEvent(manager, tenant);

        deleteAs(ordinary, tenant.path("/events/" + id)).andExpect(status().isForbidden());
        deleteAs(intruder, tenant.path("/events/" + id)).andExpect(status().isForbidden());
        mvc.perform(delete(tenant.path("/events/" + id)).with(csrf())).andExpect(status().isUnauthorized());

        getAs(manager, tenant.path("/events/" + id)).andExpect(status().isOk());
    }

    @Test
    void anUnknownEventIs404() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        deleteAs(manager, tenant.path("/events/" + java.util.UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }
}
