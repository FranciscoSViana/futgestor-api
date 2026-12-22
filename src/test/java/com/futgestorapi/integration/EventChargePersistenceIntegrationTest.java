package com.futgestorapi.integration;

import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.ChargeLine;
import com.futgestorapi.event.application.port.out.SaveEventPort;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventType;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventChargePersistenceIntegrationTest extends EndpointTestSupport {

    private static final YearMonth MONTH = YearMonth.of(2027, 1);
    private static final LocalDate DUE = LocalDate.of(2027, 2, 10);

    @Autowired
    private SaveChargePort saveCharge;
    @Autowired
    private ListChargesPort listCharges;
    @Autowired
    private SaveEventPort saveEvent;
    @Autowired
    private SaveMemberPort saveMember;

    private GroupId group() {
        return new GroupId(newTenant().groupId());
    }

    private UUID member(GroupId group) {
        return saveMember.save(Member.register(group, "Ana Souza", null, MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null)).id().value();
    }

    private UUID event(GroupId group) {
        return saveEvent.save(Event.create(group, EventType.BARBECUE, "Churrasco", LocalDate.of(2027, 1, 23), null,
                null, new BigDecimal("600"))).id().value();
    }

    private Charge monthly(GroupId group, UUID member) {
        return Charge.issue(group, member, MONTH, LocalDate.of(2027, 1, 10),
                List.of(ChargeLine.monthlyFee("Mensalidade 01/2027", new BigDecimal("70.00"))));
    }

    private Charge eventCharge(GroupId group, UUID member, UUID event) {
        return Charge.forEvent(group, member, MONTH, DUE, event, "Churrasco 23/01", new BigDecimal("150.00"));
    }

    @Test
    void theEventChargeCoexistsWithTheMonthlyChargeOfTheSameMemberAndMonth() {
        GroupId group = group();
        UUID member = member(group);
        UUID event = event(group);

        saveCharge.save(monthly(group, member));
        saveCharge.save(eventCharge(group, member, event));

        List<Charge> charges = listCharges.findByGroupAndMonth(group, MONTH);
        assertThat(charges).hasSize(2);
        assertThat(charges).extracting(Charge::eventId).containsExactlyInAnyOrder(null, event);
    }

    @Test
    void aSecondMonthlyChargeForTheSameMemberAndMonthIsStillRejected() {
        GroupId group = group();
        UUID member = member(group);
        saveCharge.save(monthly(group, member));

        assertThatThrownBy(() -> saveCharge.save(monthly(group, member)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theSameEventCannotBeChargedTwiceToTheMemberUnlessTheFirstIsCancelled() {
        GroupId group = group();
        UUID member = member(group);
        UUID event = event(group);
        Charge first = saveCharge.save(eventCharge(group, member, event));

        assertThatThrownBy(() -> saveCharge.save(eventCharge(group, member, event)))
                .isInstanceOf(DataIntegrityViolationException.class);

        saveCharge.save(first.cancel());
        saveCharge.save(eventCharge(group, member, event));

        assertThat(listCharges.findByGroupAndMonth(group, MONTH)).hasSize(2);
    }

    @Test
    void theEventIdSurvivesALoadAndSave() {
        GroupId group = group();
        UUID member = member(group);
        UUID event = event(group);
        Charge saved = saveCharge.save(eventCharge(group, member, event));

        Charge paid = saveCharge.save(saved.applyPayment(new BigDecimal("50.00")));

        assertThat(paid.eventId()).isEqualTo(event);
        assertThat(listCharges.findByGroupAndMember(group, member)).singleElement()
                .satisfies(charge -> assertThat(charge.eventId()).isEqualTo(event));
    }
}
