package com.futgestorapi.integration;

import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.ChargeLine;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BillingNotificationEndpointIntegrationTest extends EndpointTestSupport {

    private static final String ALL_ON = "{\"groupMessageEnabled\":true,\"individualMessageEnabled\":true,"
            + "\"emailEnabled\":false,\"smsEnabled\":false,\"reminderOffsets\":[-3,0,5],"
            + "\"groupTemplate\":null,\"individualTemplate\":null}";

    @Autowired
    private SaveMemberPort saveMemberPort;
    @Autowired
    private SaveChargePort saveChargePort;

    private void fee(Tenant tenant, String name, LocalDate due) {
        GroupId group = new GroupId(tenant.groupId());
        Member member = saveMemberPort.save(Member.register(
                group, name, null, MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null));
        saveChargePort.save(Charge.issue(group, member.id().value(), YearMonth.of(2027, 1), due,
                List.of(ChargeLine.monthlyFee("Mensalidade 01/2027", new BigDecimal("70.00")))));
    }

    private void seedFourMembers(Tenant tenant) {
        fee(tenant, "Ana Souza", LocalDate.of(2027, 2, 13));
        fee(tenant, "Bruno Lima", LocalDate.of(2027, 2, 10));
        fee(tenant, "Carla Dias", LocalDate.of(2027, 2, 5));
        fee(tenant, "Diego Alves", LocalDate.of(2027, 2, 1));
    }

    @Test
    void settingsStartWithDefaultsAndCanBeUpdated() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        getAs(manager, tenant.path("/billing/notifications/settings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groupMessageEnabled").value(true))
                .andExpect(jsonPath("$.individualMessageEnabled").value(false))
                .andExpect(jsonPath("$.customized").value(false))
                .andExpect(jsonPath("$.reminderOffsets[0]").value(-3))
                .andExpect(jsonPath("$.groupTemplate").value(containsString("{total}")));

        putJson(manager, tenant.path("/billing/notifications/settings"),
                "{\"groupMessageEnabled\":true,\"individualMessageEnabled\":true,\"emailEnabled\":false,"
                        + "\"smsEnabled\":true,\"reminderOffsets\":[7,0,-2,0],"
                        + "\"groupTemplate\":\"Pessoal, {quantidade} em aberto ({total}).\","
                        + "\"individualTemplate\":null}")
                .andExpect(status().isOk());

        getAs(manager, tenant.path("/billing/notifications/settings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customized").value(true))
                .andExpect(jsonPath("$.smsEnabled").value(true))
                .andExpect(jsonPath("$.reminderOffsets.length()").value(3))
                .andExpect(jsonPath("$.reminderOffsets[0]").value(-2))
                .andExpect(jsonPath("$.groupTemplate").value("Pessoal, {quantidade} em aberto ({total})."))
                .andExpect(jsonPath("$.individualTemplate").value(containsString("{nome}")))
                .andExpect(jsonPath("$.updatedBy").value(tenant.managerEmail()));
    }

    @Test
    void invalidSettingsAreRejected() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String url = tenant.path("/billing/notifications/settings");

        putJson(manager, url, ALL_ON.replace("\"groupTemplate\":null", "\"groupTemplate\":\"Oi {nome}\""))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOTIFICATION_GROUP_TEMPLATE_NAMES"));
        putJson(manager, url, ALL_ON.replace("\"individualTemplate\":null", "\"individualTemplate\":\"Oi {apelido}\""))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOTIFICATION_TEMPLATE_INVALID"));
        putJson(manager, url, ALL_ON.replace("[-3,0,5]", "[99]"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOTIFICATION_OFFSETS_INVALID"));
        putJson(manager, url, ALL_ON.replace("[-3,0,5]", "[1,2,3,4,5,6,7]"))
                .andExpect(status().isBadRequest());
        putJson(manager, url, "{\"groupMessageEnabled\":true}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void messagesFollowTheConfiguredDaysWithAGroupTextWithoutNames() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        seedFourMembers(tenant);
        putJson(manager, tenant.path("/billing/notifications/settings"), ALL_ON).andExpect(status().isOk());

        getAs(manager, tenant.path("/billing/notifications/messages?asOf=2027-02-10&scope=GROUP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(3))
                .andExpect(jsonPath("$.totalOutstanding").value(210.0))
                .andExpect(jsonPath("$.groupMessage").value(containsString("3 cobrança(s)")))
                .andExpect(jsonPath("$.groupMessage").value(containsString("R$ 210,00")))
                .andExpect(jsonPath("$.groupMessage").value(not(containsString("Ana"))))
                .andExpect(jsonPath("$.individualMessages.length()").value(0));

        getAs(manager, tenant.path("/billing/notifications/messages?asOf=2027-02-10&scope=INDIVIDUAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groupMessage").doesNotExist())
                .andExpect(jsonPath("$.individualMessages.length()").value(3))
                .andExpect(jsonPath("$.individualMessages[0].memberName").value("Ana Souza"))
                .andExpect(jsonPath("$.individualMessages[0].text").value(containsString("13/02/2027")))
                .andExpect(jsonPath("$.individualMessages[0].text").value(containsString("R$ 70,00")))
                .andExpect(jsonPath("$.individualMessages[2].memberName").value("Carla Dias"));
    }

    @Test
    void theManagerCanChargeNowWithOtherDaysOrEveryOverdueMember() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        seedFourMembers(tenant);
        putJson(manager, tenant.path("/billing/notifications/settings"), ALL_ON).andExpect(status().isOk());

        getAs(manager, tenant.path("/billing/notifications/messages?asOf=2027-02-10&scope=INDIVIDUAL&offsets=9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.individualMessages.length()").value(1))
                .andExpect(jsonPath("$.individualMessages[0].memberName").value("Diego Alves"));
        getAs(manager, tenant.path("/billing/notifications/messages?asOf=2027-02-10&scope=INDIVIDUAL&allOverdue=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allOverdue").value(true))
                .andExpect(jsonPath("$.individualMessages.length()").value(2))
                .andExpect(jsonPath("$.individualMessages[0].memberName").value("Carla Dias"))
                .andExpect(jsonPath("$.individualMessages[1].memberName").value("Diego Alves"));
    }

    @Test
    void disabledChannelsAndBadParametersAreRejected() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        getAs(manager, tenant.path("/billing/notifications/messages?scope=INDIVIDUAL"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOTIFICATION_CHANNEL_DISABLED"));
        getAs(manager, tenant.path("/billing/notifications/messages?scope=xyz"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOTIFICATION_SCOPE_INVALID"));
        getAs(manager, tenant.path("/billing/notifications/messages?offsets=abc"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOTIFICATION_OFFSETS_INVALID"));
        getAs(manager, tenant.path("/billing/notifications/messages?asOf=ontem"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyTheManagerOfTheGroupCanUseTheNotifications() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession ordinary = login(tenant.memberEmail());
        MockHttpSession intruder = login(other.managerEmail());

        for (MockHttpSession session : List.of(ordinary, intruder)) {
            getAs(session, tenant.path("/billing/notifications/settings")).andExpect(status().isForbidden());
            getAs(session, tenant.path("/billing/notifications/messages")).andExpect(status().isForbidden());
            putJson(session, tenant.path("/billing/notifications/settings"), ALL_ON)
                    .andExpect(status().isForbidden());
        }
    }
}
