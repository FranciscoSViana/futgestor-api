package com.futgestorapi.integration;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import java.time.YearMonth;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VenueEndpointIntegrationTest extends EndpointTestSupport {

    private static final String CREATE_BODY =
            "{\"name\":\"Quadra Central\",\"monthlyRent\":1410.00,\"effectiveFrom\":\"2026-09\"}";

    private String createVenue(MockHttpSession manager, Tenant tenant) throws Exception {
        return createdId(manager, tenant.path("/venues"), CREATE_BODY);
    }

    @Test
    void managerCreatesAndEveryoneInTheGroupCanRead() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());

        postJson(manager, tenant.path("/venues"), CREATE_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Quadra Central"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.currentRent").value(1410.0))
                .andExpect(jsonPath("$.rentHistory.length()").value(1))
                .andExpect(jsonPath("$.rentHistory[0].effectiveFrom").value("2026-09"))
                .andExpect(jsonPath("$.groupId").doesNotExist());

        getAs(ordinary, tenant.path("/venues"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Quadra Central"));
    }

    @Test
    void ordinaryMemberCanReadButCannotWrite() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        String id = createVenue(manager, tenant);

        getAs(ordinary, tenant.path("/venues/" + id)).andExpect(status().isOk());

        postJson(ordinary, tenant.path("/venues"), CREATE_BODY).andExpect(status().isForbidden());
        putJson(ordinary, tenant.path("/venues/" + id), "{\"name\":\"Hackeada\"}").andExpect(status().isForbidden());
        putJson(ordinary, tenant.path("/venues/" + id + "/rent"),
                "{\"effectiveFrom\":\"" + YearMonth.now().plusMonths(1) + "\",\"monthlyRent\":1}")
                .andExpect(status().isForbidden());
        postJson(ordinary, tenant.path("/venues/" + id + "/status"), "{\"action\":\"DEACTIVATE\"}")
                .andExpect(status().isForbidden());

        getAs(manager, tenant.path("/venues/" + id))
                .andExpect(jsonPath("$.name").value("Quadra Central"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void managerOfAnotherGroupIsKeptOut() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession intruder = login(other.managerEmail());

        getAs(intruder, tenant.path("/venues"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
        postJson(intruder, tenant.path("/venues"), CREATE_BODY)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));

        getAs(login(tenant.managerEmail()), tenant.path("/venues")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void venueOfAnotherGroupIsNotFoundEvenWithTheCallersOwnSlug() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        String id = createVenue(login(tenant.managerEmail()), tenant);
        MockHttpSession otherManager = login(other.managerEmail());

        getAs(otherManager, other.path("/venues/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("VENUE_NOT_FOUND"));
        putJson(otherManager, other.path("/venues/" + id), "{\"name\":\"Sequestrada\"}")
                .andExpect(status().isNotFound());
        putJson(otherManager, other.path("/venues/" + id + "/rent"),
                "{\"effectiveFrom\":\"" + YearMonth.now().plusMonths(1) + "\",\"monthlyRent\":1}")
                .andExpect(status().isNotFound());
        postJson(otherManager, other.path("/venues/" + id + "/status"), "{\"action\":\"DEACTIVATE\"}")
                .andExpect(status().isNotFound());

        getAs(login(tenant.managerEmail()), tenant.path("/venues/" + id))
                .andExpect(jsonPath("$.name").value("Quadra Central"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void writeWithoutCsrfTokenIsRejectedAndWithoutLoginIs401() throws Exception {
        Tenant tenant = newTenant();

        mvc.perform(post(tenant.path("/venues")).session(login(tenant.managerEmail()))
                        .contentType("application/json").content(CREATE_BODY))
                .andExpect(status().isForbidden());
        getAs(login(tenant.managerEmail()), tenant.path("/venues")).andExpect(jsonPath("$.length()").value(0));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(tenant.path("/venues")))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(tenant.path("/venues")).with(csrf())
                        .contentType("application/json").content(CREATE_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void renameKeepsTheSameVenue() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = createVenue(manager, tenant);

        putJson(manager, tenant.path("/venues/" + id), "{\"name\":\"Arena Norte\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Arena Norte"));

        getAs(manager, tenant.path("/venues")).andExpect(jsonPath("$.length()").value(1));
        getAs(manager, tenant.path("/venues/" + id)).andExpect(jsonPath("$.name").value("Arena Norte"));
    }

    @Test
    void rentAdjustmentReplacesFuturePricesAndIsPersisted() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = createVenue(manager, tenant);
        String near = YearMonth.now().plusMonths(1).toString();
        String far = YearMonth.now().plusMonths(3).toString();

        putJson(manager, tenant.path("/venues/" + id + "/rent"),
                "{\"effectiveFrom\":\"" + far + "\",\"monthlyRent\":1500.00}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentRent").value(1410.0))
                .andExpect(jsonPath("$.rentHistory.length()").value(2));

        // reajuste "dali para frente": o preço mais distante é substituído pelo novo
        putJson(manager, tenant.path("/venues/" + id + "/rent"),
                "{\"effectiveFrom\":\"" + near + "\",\"monthlyRent\":1450.00}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentRent").value(1410.0))
                .andExpect(jsonPath("$.rentHistory.length()").value(2))
                .andExpect(jsonPath("$.rentHistory[0].effectiveFrom").value("2026-09"))
                .andExpect(jsonPath("$.rentHistory[1].effectiveFrom").value(near))
                .andExpect(jsonPath("$.rentHistory[1].amount").value(1450.0));

        getAs(manager, tenant.path("/venues/" + id))
                .andExpect(jsonPath("$.rentHistory.length()").value(2))
                .andExpect(jsonPath("$.rentHistory[1].effectiveFrom").value(near))
                .andExpect(jsonPath("$.rentHistory[1].amount").value(1450.0));
    }

    @Test
    void rentAdjustmentInThePastIs422AndKeepsTheHistory() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = createVenue(manager, tenant);

        putJson(manager, tenant.path("/venues/" + id + "/rent"),
                "{\"effectiveFrom\":\"" + YearMonth.now().minusMonths(1) + "\",\"monthlyRent\":9999.00}")
                .andExpect(status().isUnprocessableContent());

        getAs(manager, tenant.path("/venues/" + id))
                .andExpect(jsonPath("$.rentHistory.length()").value(1))
                .andExpect(jsonPath("$.currentRent").value(1410.0));
    }

    @Test
    void deactivateAndReactivateCycleWorksAndRepeatingIsRejected() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = createVenue(manager, tenant);

        postJson(manager, tenant.path("/venues/" + id + "/status"), "{\"action\":\"DEACTIVATE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        getAs(manager, tenant.path("/venues")).andExpect(jsonPath("$[0].active").value(false));

        postJson(manager, tenant.path("/venues/" + id + "/status"), "{\"action\":\"REACTIVATE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
        postJson(manager, tenant.path("/venues/" + id + "/status"), "{\"action\":\"REACTIVATE\"}")
                .andExpect(status().isUnprocessableContent());

        getAs(manager, tenant.path("/venues/" + id)).andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void invalidInputIs400AndNothingIsCreated() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String url = tenant.path("/venues");

        postJson(manager, url, "{\"name\":\"  \",\"monthlyRent\":10}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        postJson(manager, url, "{\"name\":\"Quadra\",\"monthlyRent\":-5}").andExpect(status().isBadRequest());
        postJson(manager, url, "{\"name\":\"Quadra\",\"monthlyRent\":10.123}").andExpect(status().isBadRequest());
        postJson(manager, url, "{\"name\":\"Quadra\"}").andExpect(status().isBadRequest());
        postJson(manager, url, "{\"name\":\"Quadra\",\"monthlyRent\":10,\"effectiveFrom\":\"2027-13\"}")
                .andExpect(status().isBadRequest());
        postJson(manager, url + "/" + UUID.randomUUID() + "/status", "{\"action\":\"EXPLODIR\"}")
                .andExpect(status().isBadRequest());
        postJson(manager, url + "/" + UUID.randomUUID() + "/status", "{}").andExpect(status().isBadRequest());
        getAs(manager, url + "/nao-e-um-uuid").andExpect(status().isBadRequest());

        getAs(manager, url).andExpect(jsonPath("$.length()").value(0));
    }
}
