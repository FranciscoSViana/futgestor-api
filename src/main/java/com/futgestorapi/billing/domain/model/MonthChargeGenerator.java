package com.futgestorapi.billing.domain.model;

import com.futgestorapi.billing.domain.exception.InvalidChargeDataException;
import com.futgestorapi.plan.domain.model.MidMonthEntryRule;
import com.futgestorapi.plan.domain.model.Surcharge;
import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.domain.model.BillableMemberStatus;
import com.futgestorapi.shared.domain.model.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Calcula, sem acessar o banco, as cobranças de um mês. Gera uma cobrança por membro com pelo menos uma linha.
 */
public final class MonthChargeGenerator {

    private MonthChargeGenerator() {
    }

    public static List<Charge> generate(MonthGenerationInput input) {
        List<Charge> charges = new ArrayList<>();
        for (BillableMember member : input.members()) {
            chargeFor(input, member).ifPresent(charges::add);
        }
        return List.copyOf(charges);
    }

    private static Optional<Charge> chargeFor(MonthGenerationInput in, BillableMember member) {
        MemberMonthSetting setting = in.settings().getOrDefault(
                member.memberId(), MemberMonthSetting.standard(member.memberId()));

        if (!participates(in, member, setting)) {
            return Optional.empty();
        }

        List<ChargeLine> lines = new ArrayList<>();
        monthlyFeeLine(in, member, setting).ifPresent(lines::add);
        for (Surcharge surcharge : in.surcharges()) {
            surcharge.chargeFor(in.month(), member.memberId()).ifPresent(price -> lines.add(
                    new ChargeLine(ChargeKind.SURCHARGE, surcharge.name(), surcharge.id().value(), price.amount())));
        }
        if (lines.isEmpty()) {
            return Optional.empty();
        }

        int dueDay = setting.dueDay() != null ? setting.dueDay() : in.groupDueDay();
        LocalDate dueDate = DueDateRule.dueDate(in.month(), dueDay);
        return Optional.of(new Charge(ChargeId.newId(), in.groupId(), member.memberId(), in.month(), dueDate,
                lines, BigDecimal.ZERO, false, null));
    }

    private static boolean participates(MonthGenerationInput in, BillableMember member, MemberMonthSetting setting) {
        if (isExplicit(setting.treatment())) {
            return true;
        }
        if (YearMonth.from(member.joinedOn()).isAfter(in.month())) {
            return false;
        }
        return switch (member.status()) {
            case ACTIVE -> true;
            case ON_LEAVE -> in.policy().onLeaveCharged();
            case INACTIVE -> false;
        };
    }

    private static Optional<ChargeLine> monthlyFeeLine(
            MonthGenerationInput in, BillableMember member, MemberMonthSetting setting) {
        Optional<Money> fee = in.feePlan().feeFor(in.month());
        if (fee.isEmpty() || setting.treatment() == MonthTreatment.EXEMPT) {
            return Optional.empty();
        }

        MonthTreatment concrete = setting.treatment();
        if (concrete == MonthTreatment.DEFAULT) {
            boolean onLeave = member.status() == BillableMemberStatus.ON_LEAVE;
            if (!in.policy().monthlyFeeApplies(member.goalkeeper(), onLeave)) {
                return Optional.empty();
            }
            boolean exempted = in.exemptions().stream()
                    .anyMatch(e -> e.memberId().equals(member.memberId()) && e.appliesTo(in.month()));
            if (exempted) {
                return Optional.empty();
            }
            concrete = defaultTreatment(in, member);
        }

        String description = "Mensalidade " + label(in.month());
        BigDecimal amount;
        if (concrete == MonthTreatment.FULL) {
            amount = fee.get().amount();
        } else {
            int daysInMonth = in.month().lengthOfMonth();
            int days = proratedDays(setting, member, in.month(), daysInMonth);
            amount = MonthlyFeeCalculator.amountFor(fee.get().amount(), MonthTreatment.PRORATED, days, daysInMonth);
            description += " (proporcional)";
        }
        if (amount.signum() <= 0) {
            return Optional.empty();
        }
        return Optional.of(new ChargeLine(ChargeKind.MONTHLY_FEE, description, null, amount));
    }

    private static MonthTreatment defaultTreatment(MonthGenerationInput in, BillableMember member) {
        boolean entryMonth = YearMonth.from(member.joinedOn()).equals(in.month());
        if (entryMonth && in.policy().midMonthEntry() == MidMonthEntryRule.PRORATED) {
            return MonthTreatment.PRORATED;
        }
        return MonthTreatment.FULL;
    }

    private static int proratedDays(
            MemberMonthSetting setting, BillableMember member, YearMonth month, int daysInMonth) {
        if (setting.billableDays() != null) {
            if (setting.billableDays() > daysInMonth) {
                throw new InvalidChargeDataException("O mês tem apenas " + daysInMonth + " dias.");
            }
            return setting.billableDays();
        }
        if (YearMonth.from(member.joinedOn()).equals(month)) {
            return MonthlyFeeCalculator.billableDays(member.joinedOn(), month);
        }
        throw new InvalidChargeDataException("Informe os dias cobrados para tratar este mês como proporcional.");
    }

    private static boolean isExplicit(MonthTreatment treatment) {
        return treatment == MonthTreatment.PRORATED || treatment == MonthTreatment.FULL;
    }

    private static String label(YearMonth month) {
        return String.format("%02d/%d", month.getMonthValue(), month.getYear());
    }
}
