package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.RegenerateMonthChargesCommand;
import com.futgestorapi.billing.application.port.in.RegenerateMonthChargesUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.result.RegenerateMonthChargesResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.ChargeId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class RegenerateMonthChargesService implements RegenerateMonthChargesUseCase {

    private final ManagerAccess managerAccess;
    private final MonthChargesPlanningService planning;
    private final ListChargesPort listChargesPort;
    private final SaveChargePort saveChargePort;
    private final MonthClosureGuardService monthGuard;

    public RegenerateMonthChargesService(
            ManagerAccess managerAccess,
            MonthChargesPlanningService planning,
            ListChargesPort listChargesPort,
            SaveChargePort saveChargePort,
            MonthClosureGuardService monthGuard) {
        this.managerAccess = managerAccess;
        this.planning = planning;
        this.listChargesPort = listChargesPort;
        this.saveChargePort = saveChargePort;
        this.monthGuard = monthGuard;
    }

    @Override
    public RegenerateMonthChargesResult execute(RegenerateMonthChargesCommand command) {
        GroupId groupId = command.groupId();
        YearMonth month = command.month();
        managerAccess.requireManager(command.requestedBy(), groupId);
        monthGuard.requireOpen(groupId, month);

        Map<UUID, Charge> wantedByMember = planning.planMonth(groupId, month).stream()
                .collect(Collectors.toMap(Charge::memberId, Function.identity()));
        List<Charge> existing = listChargesPort.findByGroupAndMonth(groupId, month);
        Map<ChargeId, BigDecimal> adjustedTotals = existing.stream()
                .filter(charge -> charge.adjustsChargeId() != null && !charge.cancelled())
                .collect(Collectors.toMap(Charge::adjustsChargeId, Charge::total, BigDecimal::add));

        List<Charge> toSave = new ArrayList<>();
        int recalculated = 0;
        int adjustmentsCreated = 0;
        int keptAsIs = 0;
        BigDecimal totalAdjustments = BigDecimal.ZERO;

        for (Charge original : existing) {
            if (original.adjustsChargeId() != null || original.cancelled() || original.isOpeningBalance()
                    || original.isEventCharge()) { // NOVO
                continue;
            }
            Charge wanted = wantedByMember.get(original.memberId());
            if (wanted == null) {
                keptAsIs++;
                continue;
            }
            if (!original.hasAnyPayment()) {
                if (original.lines().equals(wanted.lines())) {
                    keptAsIs++;
                } else {
                    toSave.add(original.replaceLines(wanted.lines()));
                    recalculated++;
                }
                continue;
            }

            BigDecimal alreadyBilled = original.total().add(adjustedTotals.getOrDefault(original.id(), BigDecimal.ZERO));
            BigDecimal difference = wanted.total().subtract(alreadyBilled);
            if (command.chargeDifference() && difference.signum() > 0) {
                LocalDate dueDate = command.adjustmentDueDate() != null
                        ? command.adjustmentDueDate()
                        : original.dueDate();
                toSave.add(Charge.adjustmentFor(original, adjustmentDescription(month), difference, dueDate));
                adjustmentsCreated++;
                totalAdjustments = totalAdjustments.add(difference);
            } else {
                keptAsIs++;
            }
        }

        if (!toSave.isEmpty()) {
            saveChargePort.saveAll(toSave);
        }
        return new RegenerateMonthChargesResult(month, recalculated, adjustmentsCreated, totalAdjustments, keptAsIs);
    }

    private static String adjustmentDescription(YearMonth month) {
        return String.format("Diferença do reajuste %02d/%d", month.getMonthValue(), month.getYear());
    }
}
