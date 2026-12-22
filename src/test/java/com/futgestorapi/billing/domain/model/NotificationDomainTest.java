package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationDomainTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 2, 10);

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();
    private final UUID carla = UUID.randomUUID();

    private Charge fee(UUID member, LocalDate due, String amount) {
        return Charge.issue(group, member, YearMonth.of(2027, 1), due,
                List.of(ChargeLine.monthlyFee("Mensalidade", new BigDecimal(amount))));
    }

    @Test
    void offsetsAreSortedDistinctAndParsedFromText() {
        assertThat(new ReminderOffsets(List.of(5, 0, -3, 0)).values()).containsExactly(-3, 0, 5);
        assertThat(ReminderOffsets.parse(" 5, 0,-3 ").toCsv()).isEqualTo("-3,0,5");
        assertThat(ReminderOffsets.DEFAULT.contains(0)).isTrue();
        assertThat(ReminderOffsets.DEFAULT.contains(1)).isFalse();
    }

    @Test
    void invalidOffsetsAreRejected() {
        for (String csv : List.of("", "abc", "99", "-31", "1,2,3,4,5,6,7")) {
            assertThatThrownBy(() -> ReminderOffsets.parse(csv))
                    .isInstanceOfSatisfying(BusinessRuleException.class,
                            e -> assertThat(e.code()).isEqualTo("NOTIFICATION_OFFSETS_INVALID"));
        }
        assertThatThrownBy(() -> new ReminderOffsets(List.of())).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void templatesAreValidatedAndRendered() {
        assertThat(MessageTemplates.normalizeGroup("   ")).isNull();
        assertThat(MessageTemplates.normalizeIndividual(" Oi {nome} ")).isEqualTo("Oi {nome}");
        assertThatThrownBy(() -> MessageTemplates.normalizeGroup("Oi {nome}"))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("NOTIFICATION_GROUP_TEMPLATE_NAMES"));
        assertThatThrownBy(() -> MessageTemplates.normalizeIndividual("Oi {apelido}"))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("NOTIFICATION_TEMPLATE_INVALID"));
        assertThatThrownBy(() -> MessageTemplates.normalizeIndividual("x".repeat(1001)))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("NOTIFICATION_TEMPLATE_TOO_LONG"));
        assertThat(MessageTemplates.render("Olá, {nome}! {x}", Map.of("nome", "Ana $1")))
                .isEqualTo("Olá, Ana $1! {x}");
    }

    @Test
    void defaultsUseTheDefaultTemplatesAndOnlyTheGroupChannel() {
        NotificationSettings defaults = NotificationSettings.defaults(group);

        assertThat(defaults.groupMessageEnabled()).isTrue();
        assertThat(defaults.individualMessageEnabled()).isFalse();
        assertThat(defaults.emailEnabled()).isFalse();
        assertThat(defaults.effectiveGroupTemplate()).isEqualTo(MessageTemplates.DEFAULT_GROUP);
        assertThat(defaults.effectiveIndividualTemplate()).isEqualTo(MessageTemplates.DEFAULT_INDIVIDUAL);
        assertThat(defaults.effectiveGroupTemplate()).doesNotContain("{nome}");
    }

    @Test
    void thePlannerPicksTheConfiguredDaysAndSkipsCancelledAndPaid() {
        Charge before = fee(ana, TODAY.plusDays(3), "70");
        Charge notConfigured = fee(bruno, TODAY.minusDays(1), "70");
        Charge after = fee(carla, TODAY.minusDays(5), "70");
        Charge paid = fee(UUID.randomUUID(), TODAY, "70").applyPayment(new BigDecimal("70"));
        Charge cancelled = fee(UUID.randomUUID(), TODAY, "70").cancel();

        List<MemberReminder> reminders = ReminderPlanner.plan(
                List.of(before, notConfigured, after, paid, cancelled), TODAY, ReminderOffsets.DEFAULT);

        assertThat(reminders).extracting(MemberReminder::memberId).containsExactlyInAnyOrder(ana, carla);
    }

    @Test
    void allOverdueTakesEveryChargeDueBeforeTheDateAndGroupsByMember() {
        Charge a1 = fee(ana, TODAY.minusDays(40), "70");
        Charge a2 = fee(ana, TODAY.minusDays(10), "30");
        Charge dueToday = fee(bruno, TODAY, "70");

        List<MemberReminder> reminders = ReminderPlanner.planAllOverdue(List.of(a1, a2, dueToday), TODAY);

        assertThat(reminders).hasSize(1);
        assertThat(reminders.get(0).charges()).isEqualTo(2);
        assertThat(reminders.get(0).outstanding()).isEqualByComparingTo("100.00");
        assertThat(reminders.get(0).earliestDue()).isEqualTo(TODAY.minusDays(40));
    }
}
