package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EventBillingEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;

    private Member newMember(Tenant tenant, String name) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null));
    }

    private String newEvent(MockHttpSession manager, Tenant tenant, String cost) throws Exception {
        return createdId(manager, tenant.path("/events"),
                "{\"type\":\"BARBECUE\",\"title\":\"Churrasco\",\"date\":\"2027-01-23\",\"totalCost\":" + cost + "}");
    }

    private void setParticipants(MockHttpSession manager, Tenant tenant, String eventId, String body) throws Exception {
        putJson(manager, tenant.path("/events/" + eventId + "/participants"), body).andExpect(status().isOk());
    }

    private String participantsOfThree(Tenant tenant) {
        Member ana = newMember(tenant, "Ana Souza");
        Member bruno = newMember(tenant, "Bruno Lima");
        Member carla = newMember(tenant, "Carla Dias");
        return "{\"participants\":[{\"memberId\":\"" + carla.id().value() + "\",\"weight\":2},"
                + "{\"memberId\":\"" + ana.id().value() + "\"},{\"memberId\":\"" + bruno.id().value() + "\"}]}";
    }

    @Test
    void thePreviewShowsEachSharePerWeightWithoutChargingAnything() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = newEvent(manager, tenant, "600.00");
        setParticipants(manager, tenant, id, participantsOfThree(tenant));

        getAs(manager, tenant.path("/events/" + id + "/split"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCost").value(600.0))
                .andExpect(jsonPath("$.shares.length()").value(3))
                .andExpect(jsonPath("$.shares[0].memberName").value("Ana Souza"))
                .andExpect(jsonPath("$.shares[0].amount").value(150.0))
                .andExpect(jsonPath("$.shares[1].amount").value(150.0))
                .andExpect(jsonPath("$.shares[2].memberName").value("Carla Dias"))
                .andExpect(jsonPath("$.shares[2].amount").value(300.0));

        getAs(manager, tenant.path("/billing/months/2027-01/charges"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Churrasco"))));
    }

    @Test
    void billingCreatesTheChargesAndTheyShowUpInTheMonth() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = newEvent(manager, tenant, "600.00");
        setParticipants(manager, tenant, id, participantsOfThree(tenant));

        postJson(manager, tenant.path("/events/" + id + "/charges"), "{}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chargesCreated").value(3))
                .andExpect(jsonPath("$.totalCharged").value(600.0));

        getAs(manager, tenant.path("/billing/months/2027-01/charges"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Churrasco 23/01")));
    }

    @Test
    void billingTwiceIsAConflict() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = newEvent(manager, tenant, "600.00");
        setParticipants(manager, tenant, id, participantsOfThree(tenant));
        postJson(manager, tenant.path("/events/" + id + "/charges"), "{}").andExpect(status().isCreated());

        postJson(manager, tenant.path("/events/" + id + "/charges"), "{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EVENT_ALREADY_BILLED"));
    }

    @Test
    void anEventWithoutPayingParticipantsOrCostIsRejected() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String noPeople = newEvent(manager, tenant, "100.00");
        String noCost = newEvent(manager, tenant, "0");
        setParticipants(manager, tenant, noCost, participantsOfThree(tenant));

        postJson(manager, tenant.path("/events/" + noPeople + "/charges"), "{}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("EVENT_NO_PAYING_PARTICIPANTS"));
        postJson(manager, tenant.path("/events/" + noCost + "/charges"), "{}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("EVENT_COST_REQUIRED"));
    }

    @Test
    void onlyTheManagerOfTheGroupCanSplitOrBill() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        MockHttpSession intruder = login(other.managerEmail());
        String id = newEvent(manager, tenant, "100.00");

        getAs(ordinary, tenant.path("/events/" + id + "/split")).andExpect(status().isForbidden());
        postJson(ordinary, tenant.path("/events/" + id + "/charges"), "{}").andExpect(status().isForbidden());
        postJson(intruder, tenant.path("/events/" + id + "/charges"), "{}").andExpect(status().isForbidden());
    }
}
