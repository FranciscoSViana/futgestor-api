package com.futgestorapi.plan.domain.model;

import com.futgestorapi.plan.domain.exception.InvalidPlanDataException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberFeeExemptionTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);

    private static YearMonth month(int year, int month) {
        return YearMonth.of(year, month);
    }

    @Test
    void openEndedExemptionAppliesFromItsStartForever() {
        MemberFeeExemption exemption = MemberFeeExemption.grant(GROUP, UUID.randomUUID(), month(2027, 3), null, null);

        assertThat(exemption.appliesTo(month(2027, 2))).isFalse();
        assertThat(exemption.appliesTo(month(2027, 3))).isTrue();
        assertThat(exemption.appliesTo(month(2030, 1))).isTrue();
    }

    @Test
    void boundedExemptionAppliesOnlyInsideTheWindow() {
        MemberFeeExemption exemption =
                MemberFeeExemption.grant(GROUP, UUID.randomUUID(), month(2027, 3), month(2027, 5), "Lesão");

        assertThat(exemption.appliesTo(month(2027, 3))).isTrue();
        assertThat(exemption.appliesTo(month(2027, 5))).isTrue();
        assertThat(exemption.appliesTo(month(2027, 6))).isFalse();
    }

    @Test
    void endBeforeStartIsRejected() {
        assertThatThrownBy(() -> MemberFeeExemption.grant(GROUP, UUID.randomUUID(), month(2027, 3), month(2027, 2), null))
                .isInstanceOf(InvalidPlanDataException.class);
    }

    @Test
    void endAtShortensTheExemption() {
        MemberFeeExemption exemption = MemberFeeExemption.grant(GROUP, UUID.randomUUID(), month(2026, 1), null, null)
                .endAt(month(2026, 11), DEC_2026);

        assertThat(exemption.appliesTo(month(2026, 11))).isTrue();
        assertThat(exemption.appliesTo(DEC_2026)).isFalse();
    }

    @Test
    void endAtBeforeLastMonthIsRejected() {
        MemberFeeExemption exemption = MemberFeeExemption.grant(GROUP, UUID.randomUUID(), month(2026, 1), null, null);

        assertThatThrownBy(() -> exemption.endAt(month(2026, 10), DEC_2026))
                .isInstanceOf(InvalidPlanDataException.class);
    }

    @Test
    void reasonIsTrimmedBlankBecomesNullAndTooLongIsRejected() {
        UUID member = UUID.randomUUID();

        assertThat(MemberFeeExemption.grant(GROUP, member, month(2027, 1), null, "  Lesão  ").reason())
                .isEqualTo("Lesão");
        assertThat(MemberFeeExemption.grant(GROUP, member, month(2027, 1), null, "   ").reason()).isNull();
        assertThatThrownBy(() -> MemberFeeExemption.grant(GROUP, member, month(2027, 1), null, "x".repeat(201)))
                .isInstanceOf(InvalidPlanDataException.class);
    }
}
