package com.futgestorapi.plan.domain.model;

import com.futgestorapi.plan.domain.exception.InvalidPlanDataException;
import com.futgestorapi.plan.domain.exception.InvalidPlanStateException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SurchargeTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);
    private static final YearMonth MAR_2027 = YearMonth.of(2027, 3);

    private final UUID ana = UUID.randomUUID();
    private final UUID beto = UUID.randomUUID();

    private Surcharge oneOff() {
        return Surcharge.create(GROUP, "  Churrasco ", Money.of("10"), MAR_2027, false);
    }

    private Surcharge recurring() {
        return Surcharge.create(GROUP, "Taxa mensal", Money.of("10"), MAR_2027, true);
    }

    @Test
    void oneOffAppliesOnlyInItsOwnMonth() {
        Surcharge surcharge = oneOff();

        assertThat(surcharge.name()).isEqualTo("Churrasco");
        assertThat(surcharge.appliesTo(YearMonth.of(2027, 2))).isFalse();
        assertThat(surcharge.appliesTo(MAR_2027)).isTrue();
        assertThat(surcharge.appliesTo(YearMonth.of(2027, 4))).isFalse();
        assertThat(surcharge.chargeFor(MAR_2027, ana)).contains(Money.of("10.00"));
    }

    @Test
    void recurringAppliesFromItsFirstMonthOnwards() {
        Surcharge surcharge = recurring();

        assertThat(surcharge.appliesTo(YearMonth.of(2027, 2))).isFalse();
        assertThat(surcharge.appliesTo(MAR_2027)).isTrue();
        assertThat(surcharge.appliesTo(YearMonth.of(2028, 12))).isTrue();
    }

    @Test
    void deactivationStopsFromThatMonthAndKeepsThePast() {
        Surcharge surcharge = recurring().deactivateFrom(YearMonth.of(2027, 7), DEC_2026);

        assertThat(surcharge.deactivated()).isTrue();
        assertThat(surcharge.appliesTo(YearMonth.of(2027, 6))).isTrue();
        assertThat(surcharge.appliesTo(YearMonth.of(2027, 7))).isFalse();
        assertThat(surcharge.appliesTo(YearMonth.of(2027, 12))).isFalse();
    }

    @Test
    void deactivationInThePastOrTwiceIsRejected() {
        Surcharge surcharge = recurring();

        assertThatThrownBy(() -> surcharge.deactivateFrom(YearMonth.of(2026, 6), DEC_2026))
                .isInstanceOf(InvalidPlanDataException.class);
        assertThatThrownBy(() -> surcharge.deactivateFrom(MAR_2027, DEC_2026)
                .deactivateFrom(YearMonth.of(2027, 6), DEC_2026))
                .isInstanceOf(InvalidPlanStateException.class);
    }

    @Test
    void adjustmentChangesTheFutureAndKeepsThePast() {
        Surcharge surcharge = Surcharge.create(GROUP, "Taxa mensal", Money.of("10"), YearMonth.of(2026, 1), true)
                .adjustAmount(DEC_2026, Money.of("15"), DEC_2026);

        assertThat(surcharge.chargeFor(YearMonth.of(2026, 11), ana)).contains(Money.of("10.00"));
        assertThat(surcharge.chargeFor(DEC_2026, ana)).contains(Money.of("15.00"));
        assertThat(surcharge.chargeFor(MAR_2027, ana)).contains(Money.of("15.00"));
    }

    @Test
    void adjustmentInDecemberRepricesAOneOffScheduledForLater() {
        Surcharge surcharge = oneOff().adjustAmount(DEC_2026, Money.of("15"), DEC_2026);

        assertThat(surcharge.chargeFor(MAR_2027, ana)).contains(Money.of("15.00"));
    }

    @Test
    void deactivatedSurchargeCannotBeAdjustedOrGetNewExemptions() {
        Surcharge deactivated = recurring().deactivateFrom(MAR_2027, DEC_2026);

        assertThatThrownBy(() -> deactivated.adjustAmount(DEC_2026, Money.of("15"), DEC_2026))
                .isInstanceOf(InvalidPlanStateException.class);
        assertThatThrownBy(() -> deactivated.exempt(ana)).isInstanceOf(InvalidPlanStateException.class);
    }

    @Test
    void exemptMemberIsNotChargedButOthersAre() {
        Surcharge surcharge = oneOff().exempt(ana);

        assertThat(surcharge.chargeFor(MAR_2027, ana)).isEmpty();
        assertThat(surcharge.chargeFor(MAR_2027, beto)).contains(Money.of("10.00"));
    }

    @Test
    void exemptionIsIdempotentAndCanBeRemoved() {
        Surcharge surcharge = oneOff().exempt(ana).exempt(ana);

        assertThat(surcharge.exemptMembers()).containsExactly(ana);
        assertThat(surcharge.removeExemption(ana).chargeFor(MAR_2027, ana)).contains(Money.of("10.00"));
    }

    @Test
    void rejectsInvalidNameAndNonPositiveAmount() {
        assertThatThrownBy(() -> Surcharge.create(GROUP, " ", Money.of("10"), MAR_2027, false))
                .isInstanceOf(InvalidPlanDataException.class);
        assertThatThrownBy(() -> Surcharge.create(GROUP, "S".repeat(61), Money.of("10"), MAR_2027, false))
                .isInstanceOf(InvalidPlanDataException.class);
        assertThatThrownBy(() -> Surcharge.create(GROUP, "Churrasco", Money.ZERO, MAR_2027, false))
                .isInstanceOf(InvalidPlanDataException.class);
    }

    @Test
    void renameKeepsEverythingElse() {
        Surcharge surcharge = oneOff().exempt(ana);

        Surcharge renamed = surcharge.rename("Churrasco de fim de mês");

        assertThat(renamed.id()).isEqualTo(surcharge.id());
        assertThat(renamed.name()).isEqualTo("Churrasco de fim de mês");
        assertThat(renamed.exemptMembers()).containsExactly(ana);
    }
}
