package com.futgestorapi.billing.domain.model;

import com.futgestorapi.billing.domain.exception.InvalidChargeDataException;
import com.futgestorapi.plan.domain.model.*;
import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.domain.model.BillableMemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MonthChargeGeneratorTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final YearMonth JAN = YearMonth.of(2027, 1);
    private static final LocalDate VETERAN = LocalDate.of(2020, 3, 1);

    private final UUID memberId = UUID.randomUUID();

    private static MonthlyFeePlan fee70() {
        return MonthlyFeePlan.start(GROUP, Money.of("70.00"), JAN);
    }

    private static Surcharge barbecue(boolean recurring) {
        return Surcharge.create(GROUP, "Churrasco", Money.of("15.00"), JAN, recurring);
    }

    private BillableMember member(LocalDate joinedOn, boolean goalkeeper, BillableMemberStatus status) {
        return new BillableMember(memberId, joinedOn, goalkeeper, status);
    }

    private MonthGenerationInput input(
            YearMonth month, FeePolicy policy, MonthlyFeePlan plan, List<Surcharge> surcharges,
            List<MemberFeeExemption> exemptions, BillableMember member, MemberMonthSetting... settings) {
        Map<UUID, MemberMonthSetting> byMember = new HashMap<>();
        for (MemberMonthSetting setting : settings) {
            byMember.put(setting.memberId(), setting);
        }
        return new MonthGenerationInput(GROUP, month, 10, policy, plan, surcharges, exemptions,
                List.of(member), byMember);
    }

    private List<Charge> generate(BillableMember member, MemberMonthSetting... settings) {
        return MonthChargeGenerator.generate(
                input(JAN, FeePolicy.defaults(GROUP), fee70(), List.of(), List.of(), member, settings));
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    @Test
    void activeMemberPaysFullFeeOnGroupDueDay() {
        List<Charge> charges = generate(member(VETERAN, false, BillableMemberStatus.ACTIVE));

        assertThat(charges).hasSize(1);
        Charge charge = charges.get(0);
        assertThat(charge.total()).isEqualByComparingTo(money("70.00"));
        assertThat(charge.dueDate()).isEqualTo(LocalDate.of(2027, 1, 10));
        assertThat(charge.lines()).hasSize(1);
        assertThat(charge.lines().get(0).kind()).isEqualTo(ChargeKind.MONTHLY_FEE);
    }

    @Test
    void goalkeeperIsExemptFromFeeButPaysSurcharge() {
        List<Charge> charges = MonthChargeGenerator.generate(input(JAN, FeePolicy.defaults(GROUP), fee70(),
                List.of(barbecue(false)), List.of(), member(VETERAN, true, BillableMemberStatus.ACTIVE)));

        assertThat(charges).hasSize(1);
        assertThat(charges.get(0).total()).isEqualByComparingTo(money("15.00"));
        assertThat(charges.get(0).lines().get(0).kind()).isEqualTo(ChargeKind.SURCHARGE);
    }

    @Test
    void goalkeeperWithoutSurchargeGeneratesNothing() {
        assertThat(generate(member(VETERAN, true, BillableMemberStatus.ACTIVE))).isEmpty();
    }

    @Test
    void entryMonthIsProratedByDefault() {
        List<Charge> charges = generate(member(LocalDate.of(2027, 1, 16), false, BillableMemberStatus.ACTIVE));

        assertThat(charges.get(0).total()).isEqualByComparingTo(money("36.13"));
        assertThat(charges.get(0).lines().get(0).description()).contains("proporcional");
    }

    @Test
    void entryMonthIsFullWhenPolicySaysSo() {
        FeePolicy policy = FeePolicy.defaults(GROUP).withMidMonthEntry(MidMonthEntryRule.FULL);

        List<Charge> charges = MonthChargeGenerator.generate(input(JAN, policy, fee70(), List.of(), List.of(),
                member(LocalDate.of(2027, 1, 16), false, BillableMemberStatus.ACTIVE)));

        assertThat(charges.get(0).total()).isEqualByComparingTo(money("70.00"));
    }

    @Test
    void individualExemptionRemovesFee() {
        MemberFeeExemption exemption = MemberFeeExemption.grant(GROUP, memberId, JAN, null, "bolsa");

        List<Charge> charges = MonthChargeGenerator.generate(input(JAN, FeePolicy.defaults(GROUP), fee70(),
                List.of(), List.of(exemption), member(VETERAN, false, BillableMemberStatus.ACTIVE)));

        assertThat(charges).isEmpty();
    }

    @Test
    void exemptTreatmentRemovesFee() {
        List<Charge> charges = generate(member(VETERAN, false, BillableMemberStatus.ACTIVE),
                new MemberMonthSetting(memberId, MonthTreatment.EXEMPT, null, null));

        assertThat(charges).isEmpty();
    }

    @Test
    void inactiveMemberIsNotChargedByDefault() {
        assertThat(generate(member(VETERAN, false, BillableMemberStatus.INACTIVE))).isEmpty();
    }

    @Test
    void inactiveMemberIsChargedWhenManagerChoosesFull() {
        List<Charge> charges = generate(member(VETERAN, false, BillableMemberStatus.INACTIVE),
                new MemberMonthSetting(memberId, MonthTreatment.FULL, null, null));

        assertThat(charges.get(0).total()).isEqualByComparingTo(money("70.00"));
    }

    @Test
    void exitMonthCanBeProratedWithInformedDays() {
        List<Charge> charges = generate(member(VETERAN, false, BillableMemberStatus.INACTIVE),
                new MemberMonthSetting(memberId, MonthTreatment.PRORATED, null, 10));

        assertThat(charges.get(0).total()).isEqualByComparingTo(money("22.58"));
    }

    @Test
    void proratedWithoutDaysForVeteranIsRejected() {
        BillableMember veteran = member(VETERAN, false, BillableMemberStatus.ACTIVE);
        MemberMonthSetting prorated = new MemberMonthSetting(memberId, MonthTreatment.PRORATED, null, null);

        assertThatThrownBy(() -> generate(veteran, prorated)).isInstanceOf(InvalidChargeDataException.class);
    }

    @Test
    void memberDueDayOverridesGroupDueDay() {
        List<Charge> charges = generate(member(VETERAN, false, BillableMemberStatus.ACTIVE),
                new MemberMonthSetting(memberId, MonthTreatment.DEFAULT, 20, null));

        assertThat(charges.get(0).dueDate()).isEqualTo(LocalDate.of(2027, 1, 20));
    }

    @Test
    void dueDayIsClampedToMonthLength() {
        YearMonth february = YearMonth.of(2027, 2);
        MonthGenerationInput in = new MonthGenerationInput(GROUP, february, 31, FeePolicy.defaults(GROUP), fee70(),
                List.of(), List.of(), List.of(member(VETERAN, false, BillableMemberStatus.ACTIVE)), Map.of());

        assertThat(MonthChargeGenerator.generate(in).get(0).dueDate()).isEqualTo(LocalDate.of(2027, 2, 28));
    }

    @Test
    void memberWhoHasNotJoinedYetIsNotCharged() {
        assertThat(generate(member(LocalDate.of(2027, 2, 1), false, BillableMemberStatus.ACTIVE))).isEmpty();
    }

    @Test
    void onLeaveMemberIsNotChargedByDefault() {
        assertThat(generate(member(VETERAN, false, BillableMemberStatus.ON_LEAVE))).isEmpty();
    }

    @Test
    void onLeaveMemberIsChargedWhenPolicySaysSo() {
        FeePolicy policy = FeePolicy.defaults(GROUP).withOnLeaveCharged(true);

        List<Charge> charges = MonthChargeGenerator.generate(input(JAN, policy, fee70(), List.of(), List.of(),
                member(VETERAN, false, BillableMemberStatus.ON_LEAVE)));

        assertThat(charges.get(0).total()).isEqualByComparingTo(money("70.00"));
    }

    @Test
    void surchargeIsAddedToTheSameCharge() {
        List<Charge> charges = MonthChargeGenerator.generate(input(JAN, FeePolicy.defaults(GROUP), fee70(),
                List.of(barbecue(false)), List.of(), member(VETERAN, false, BillableMemberStatus.ACTIVE)));

        assertThat(charges).hasSize(1);
        assertThat(charges.get(0).lines()).hasSize(2);
        assertThat(charges.get(0).total()).isEqualByComparingTo(money("85.00"));
    }

    @Test
    void exemptedMemberDoesNotPaySurcharge() {
        List<Charge> charges = MonthChargeGenerator.generate(input(JAN, FeePolicy.defaults(GROUP), fee70(),
                List.of(barbecue(false).exempt(memberId)), List.of(),
                member(VETERAN, false, BillableMemberStatus.ACTIVE)));

        assertThat(charges.get(0).total()).isEqualByComparingTo(money("70.00"));
    }

    @Test
    void oneOffSurchargeDoesNotApplyInOtherMonths() {
        YearMonth february = YearMonth.of(2027, 2);

        List<Charge> charges = MonthChargeGenerator.generate(input(february, FeePolicy.defaults(GROUP), fee70(),
                List.of(barbecue(false)), List.of(), member(VETERAN, false, BillableMemberStatus.ACTIVE)));

        assertThat(charges.get(0).total()).isEqualByComparingTo(money("70.00"));
    }

    @Test
    void monthWithoutConfiguredFeeChargesOnlySurcharges() {
        MonthlyFeePlan startsLater = MonthlyFeePlan.start(GROUP, Money.of("70.00"), YearMonth.of(2027, 2));

        List<Charge> charges = MonthChargeGenerator.generate(input(JAN, FeePolicy.defaults(GROUP), startsLater,
                List.of(barbecue(false)), List.of(), member(VETERAN, false, BillableMemberStatus.ACTIVE)));

        assertThat(charges.get(0).total()).isEqualByComparingTo(money("15.00"));
    }
}
