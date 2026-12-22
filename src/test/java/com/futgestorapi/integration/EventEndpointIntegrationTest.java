package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EventEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;

    private Member newMember(Tenant tenant, String name) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null));
    }

    private static String eventBody(String title, String date) {
        return "{\"type\":\"BARBECUE\",\"title\":\"" + title + "\",\"date\":\"" + date
                + "\",\"location\":\"Sede\",\"notes\":null,\"totalCost\":600.00}";
    }

    private String newEvent(MockHttpSession manager, Tenant tenant, String title, String date) throws Exception {
        return createdId(manager, tenant.path("/events"), eventBody(title, date));
    }

    @Test
    void theManagerCreatesAnEventAndReadsItBack() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        postJson(manager, tenant.path("/events"), eventBody("Churrasco de fim de ano", "2027-01-23"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("BARBECUE"))
                .andExpect(jsonPath("$.title").value("Churrasco de fim de ano"))
                .andExpect(jsonPath("$.totalCost").value(600.0))
                .andExpect(jsonPath("$.participants.length()").value(0));

        String id = newEvent(manager, tenant, "Outro", "2027-02-10");
        getAs(manager, tenant.path("/events/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Outro"))
                .andExpect(jsonPath("$.date").value("2027-02-10"));
    }

    @Test
    void theListShowsTheNewestEventFirst() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        newEvent(manager, tenant, "Primeiro", "2027-01-10");
        newEvent(manager, tenant, "Segundo", "2027-03-10");

        getAs(manager, tenant.path("/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Segundo"))
                .andExpect(jsonPath("$[1].title").value("Primeiro"))
                .andExpect(jsonPath("$[0].participantCount").value(0));
    }

    @Test
    void theManagerUpdatesTheDetails() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = newEvent(manager, tenant, "Antes", "2027-01-10");

        putJson(manager, tenant.path("/events/" + id),
                "{\"type\":\"SOCIAL\",\"title\":\"Depois\",\"date\":\"2027-01-11\",\"location\":\"Bar\","
                        + "\"notes\":\"Levar dinheiro\",\"totalCost\":150.00}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("SOCIAL"))
                .andExpect(jsonPath("$.title").value("Depois"))
                .andExpect(jsonPath("$.location").value("Bar"))
                .andExpect(jsonPath("$.totalCost").value(150.0));
    }

    @Test
    void participantsAreReplacedWithTheirWeightsAndListedByName() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = newEvent(manager, tenant, "Churrasco", "2027-01-23");
        Member ana = newMember(tenant, "Ana Souza");
        Member bruno = newMember(tenant, "Bruno Lima");

        putJson(manager, tenant.path("/events/" + id + "/participants"),
                "{\"participants\":[{\"memberId\":\"" + bruno.id().value() + "\"},"
                        + "{\"memberId\":\"" + ana.id().value() + "\",\"weight\":2}]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.participants.length()").value(2))
                .andExpect(jsonPath("$.participants[0].memberName").value("Ana Souza"))
                .andExpect(jsonPath("$.participants[0].weight").value(2.0))
                .andExpect(jsonPath("$.participants[1].memberName").value("Bruno Lima"))
                .andExpect(jsonPath("$.participants[1].weight").value(1.0));

        getAs(manager, tenant.path("/events"))
                .andExpect(jsonPath("$[0].participantCount").value(2));

        putJson(manager, tenant.path("/events/" + id + "/participants"), "{\"participants\":[]}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.participants.length()").value(0));
    }

    @Test
    void aMemberFromAnotherGroupIsRejected() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = newEvent(manager, tenant, "Churrasco", "2027-01-23");
        Member stranger = newMember(other, "De Fora");

        putJson(manager, tenant.path("/events/" + id + "/participants"),
                "{\"participants\":[{\"memberId\":\"" + stranger.id().value() + "\"}]}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("EVENT_MEMBER_NOT_FOUND"));
    }

    @Test
    void aRepeatedParticipantIsRejected() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = newEvent(manager, tenant, "Churrasco", "2027-01-23");
        Member ana = newMember(tenant, "Ana Souza");
        String entry = "{\"memberId\":\"" + ana.id().value() + "\"}";

        putJson(manager, tenant.path("/events/" + id + "/participants"),
                "{\"participants\":[" + entry + "," + entry + "]}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("EVENT_PARTICIPANT_DUPLICATED"));
    }

    @Test
    void anUnknownTypeIsRejectedWithAClearCode() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        postJson(manager, tenant.path("/events"),
                "{\"type\":\"FESTA\",\"title\":\"Festa\",\"date\":\"2027-01-23\",\"totalCost\":10}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("EVENT_TYPE_INVALID"));
    }

    @Test
    void invalidFieldsAreRejectedByValidation() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        postJson(manager, tenant.path("/events"),
                "{\"type\":\"BARBECUE\",\"title\":\"\",\"date\":\"2027-01-23\",\"totalCost\":10}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        postJson(manager, tenant.path("/events"),
                "{\"type\":\"BARBECUE\",\"title\":\"Churrasco\",\"date\":\"2027-01-23\",\"totalCost\":-5}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void anUnknownEventOrOneFromAnotherGroupIsNotFound() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession otherManager = login(other.managerEmail());
        String id = newEvent(manager, tenant, "Churrasco", "2027-01-23");

        getAs(manager, tenant.path("/events/" + java.util.UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));
        getAs(otherManager, other.path("/events/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));
    }

    @Test
    void onlyTheManagerOfTheGroupCanUseTheEndpoints() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession ordinary = login(tenant.memberEmail());
        MockHttpSession intruder = login(other.managerEmail());
        String listUrl = tenant.path("/events");

        getAs(ordinary, listUrl).andExpect(status().isForbidden());
        postJson(ordinary, listUrl, eventBody("Churrasco", "2027-01-23")).andExpect(status().isForbidden());
        getAs(intruder, listUrl)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
        mvc.perform(get(listUrl)).andExpect(status().isUnauthorized());
    }
}
