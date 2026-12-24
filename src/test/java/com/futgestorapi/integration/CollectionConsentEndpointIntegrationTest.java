package com.futgestorapi.integration;

import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.PhoneNumber;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CollectionConsentEndpointIntegrationTest extends EndpointTestSupport {

    @Autowired
    private SaveMemberPort saveMemberPort;

    private Member newMember(Tenant tenant, String name, PhoneNumber phone) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, phone, MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null));
    }

    private static String body(boolean whatsapp) {
        return "{\"whatsapp\":" + whatsapp + "}";
    }

    @Test
    void theManagerGrantsAndRevokesAndTheListShowsOnlyWhoAuthorized() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member ana = newMember(tenant, "Ana Souza", new PhoneNumber("86999998888"));
        newMember(tenant, "Bruno Lima", new PhoneNumber("86988887777"));
        String id = ana.id().value().toString();

        getAs(manager, tenant.path("/members/collection-consents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        putJson(manager, tenant.path("/members/" + id + "/collection-consent"), body(true))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(id))
                .andExpect(jsonPath("$.whatsapp").value(true));

        getAs(manager, tenant.path("/members/collection-consents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].memberId").value(id));

        putJson(manager, tenant.path("/members/" + id + "/collection-consent"), body(false))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.whatsapp").value(false));

        getAs(manager, tenant.path("/members/collection-consents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void cannotAuthorizeAMemberWithoutAPhone() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member semTelefone = newMember(tenant, "Carla Dias", null);

        putJson(manager, tenant.path("/members/" + semTelefone.id().value() + "/collection-consent"), body(true))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PHONE_REQUIRED_FOR_CONSENT"));
    }

    @Test
    void aMemberOfAnotherGroupIsNotFound() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member stranger = newMember(other, "Outro Grupo", new PhoneNumber("86999998888"));

        putJson(manager, tenant.path("/members/" + stranger.id().value() + "/collection-consent"), body(true))
                .andExpect(status().isNotFound());
    }

    @Test
    void aMissingFlagIsABadRequest() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        Member ana = newMember(tenant, "Ana Souza", new PhoneNumber("86999998888"));

        putJson(manager, tenant.path("/members/" + ana.id().value() + "/collection-consent"), "{}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void anOrdinaryMemberCannotSeeOrChangeConsents() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession member = login(tenant.memberEmail());
        Member ana = newMember(tenant, "Ana Souza", new PhoneNumber("86999998888"));

        getAs(member, tenant.path("/members/collection-consents")).andExpect(status().isForbidden());
        putJson(member, tenant.path("/members/" + ana.id().value() + "/collection-consent"), body(true))
                .andExpect(status().isForbidden());
    }
}
