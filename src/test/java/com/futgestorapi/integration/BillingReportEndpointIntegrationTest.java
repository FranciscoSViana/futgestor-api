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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BillingReportEndpointIntegrationTest extends EndpointTestSupport {

    private static final YearMonth JANUARY = YearMonth.of(2027, 1);

    @Autowired
    private SaveMemberPort saveMemberPort;
    @Autowired
    private SaveChargePort saveChargePort;

    private Member newMember(Tenant tenant, String name) {
        return saveMemberPort.save(Member.register(
                new GroupId(tenant.groupId()), name, null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null));
    }

    private void januaryFee(Tenant tenant, Member member, String paid) {
        Charge charge = Charge.issue(new GroupId(tenant.groupId()), member.id().value(), JANUARY,
                LocalDate.of(2027, 1, 10), List.of(ChargeLine.monthlyFee("Mensalidade 01/2027", new BigDecimal("70.00"))));
        saveChargePort.save(new BigDecimal(paid).signum() > 0 ? charge.applyPayment(new BigDecimal(paid)) : charge);
    }

    @Test
    void delinquencyListsOnlyWhoStillOwesAndTheCsvMatches() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        januaryFee(tenant, newMember(tenant, "Ana Souza"), "0");
        januaryFee(tenant, newMember(tenant, "Bruno Lima"), "70.00");

        getAs(manager, tenant.path("/billing/reports/delinquency?asOf=2027-02-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members.length()").value(1))
                .andExpect(jsonPath("$.members[0].memberName").value("Ana Souza"))
                .andExpect(jsonPath("$.members[0].outstanding").value(70.0))
                .andExpect(jsonPath("$.members[0].daysLate").value(22))
                .andExpect(jsonPath("$.totalOutstanding").value(70.0));

        getAs(manager, tenant.path("/billing/reports/delinquency/export?asOf=2027-02-01"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("inadimplencia-2027-02-01.csv")))
                .andExpect(content().string(containsString("Ana Souza;1;70,00;10/01/2027;22")));
    }

    @Test
    void delinquencyWithoutADateAndWithABadDate() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        getAs(manager, tenant.path("/billing/reports/delinquency"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members.length()").value(0));
        getAs(manager, tenant.path("/billing/reports/delinquency?asOf=ontem"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void collectionSummarizesTheMonth() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        januaryFee(tenant, newMember(tenant, "Ana Souza"), "0");
        januaryFee(tenant, newMember(tenant, "Bruno Lima"), "70.00");

        getAs(manager, tenant.path("/billing/reports/collection?from=2027-01&to=2027-02"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.billed").value(140.0))
                .andExpect(jsonPath("$.paid").value(70.0))
                .andExpect(jsonPath("$.outstanding").value(70.0))
                .andExpect(jsonPath("$.months.length()").value(2))
                .andExpect(jsonPath("$.months[0].month").value("2027-01"))
                .andExpect(jsonPath("$.months[0].chargeCount").value(2))
                .andExpect(jsonPath("$.months[0].billedByKind.MONTHLY_FEE").value(140.0))
                .andExpect(jsonPath("$.months[0].countByStatus.PAID").value(1))
                .andExpect(jsonPath("$.months[1].chargeCount").value(0));
    }

    @Test
    void collectionRejectsABadPeriod() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());

        getAs(manager, tenant.path("/billing/reports/collection?from=2027-03&to=2027-01"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("REPORT_PERIOD_INVALID"));
        getAs(manager, tenant.path("/billing/reports/collection?from=2027-01"))
                .andExpect(status().isBadRequest());
        getAs(manager, tenant.path("/billing/reports/collection?from=janeiro&to=2027-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void theEventSummaryBeforeAndAfterBilling() throws Exception {
        Tenant tenant = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        String id = createdId(manager, tenant.path("/events"),
                "{\"type\":\"BARBECUE\",\"title\":\"Churrasco\",\"date\":\"2027-01-23\",\"totalCost\":600.00}");
        Member ana = newMember(tenant, "Ana Souza");
        Member bruno = newMember(tenant, "Bruno Lima");
        Member carla = newMember(tenant, "Carla Dias");
        putJson(manager, tenant.path("/events/" + id + "/participants"),
                "{\"participants\":[{\"memberId\":\"" + carla.id().value() + "\",\"weight\":2},"
                        + "{\"memberId\":\"" + ana.id().value() + "\"},{\"memberId\":\"" + bruno.id().value() + "\"}]}")
                .andExpect(status().isOk());

        getAs(manager, tenant.path("/events/" + id + "/billing-summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Churrasco"))
                .andExpect(jsonPath("$.chargeCount").value(0))
                .andExpect(jsonPath("$.billed").value(0.0))
                .andExpect(jsonPath("$.notBilled").value(600.0));

        postJson(manager, tenant.path("/events/" + id + "/charges"), "{}").andExpect(status().isCreated());

        getAs(manager, tenant.path("/events/" + id + "/billing-summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chargeCount").value(3))
                .andExpect(jsonPath("$.billed").value(600.0))
                .andExpect(jsonPath("$.paid").value(0.0))
                .andExpect(jsonPath("$.outstanding").value(600.0))
                .andExpect(jsonPath("$.notBilled").value(0.0))
                .andExpect(jsonPath("$.items[0].memberName").value("Ana Souza"))
                .andExpect(jsonPath("$.items[0].status").value("OPEN"))
                .andExpect(jsonPath("$.items[2].total").value(300.0));
    }

    @Test
    void aMissingEventIsNotFoundAndOnlyTheManagerCanReadTheReports() throws Exception {
        Tenant tenant = newTenant();
        Tenant other = newTenant();
        MockHttpSession manager = login(tenant.managerEmail());
        MockHttpSession ordinary = login(tenant.memberEmail());
        MockHttpSession intruder = login(other.managerEmail());

        getAs(manager, tenant.path("/events/" + java.util.UUID.randomUUID() + "/billing-summary"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));
        getAs(ordinary, tenant.path("/billing/reports/delinquency")).andExpect(status().isForbidden());
        getAs(ordinary, tenant.path("/billing/reports/collection?from=2027-01&to=2027-01")).andExpect(status().isForbidden());
        getAs(ordinary, tenant.path("/billing/reports/delinquency/export")).andExpect(status().isForbidden());
        getAs(intruder, tenant.path("/billing/reports/delinquency")).andExpect(status().isForbidden());
    }
}
