package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GenerateMonthChargesCommand;
import com.futgestorapi.billing.application.port.in.GenerateMonthChargesUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.result.GenerateMonthChargesResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class GenerateMonthChargesService implements GenerateMonthChargesUseCase {

    private final ManagerAccess managerAccess;
    private final MonthChargesPlanningService planning;
    private final ListChargesPort listChargesPort;
    private final SaveChargePort saveChargePort;

    public GenerateMonthChargesService(
            ManagerAccess managerAccess,
            MonthChargesPlanningService planning,
            ListChargesPort listChargesPort,
            SaveChargePort saveChargePort) {
        this.managerAccess = managerAccess;
        this.planning = planning;
        this.listChargesPort = listChargesPort;
        this.saveChargePort = saveChargePort;
    }

    @Override
    public GenerateMonthChargesResult execute(GenerateMonthChargesCommand command) {
        GroupId groupId = command.groupId();
        YearMonth month = command.month();
        managerAccess.requireManager(command.requestedBy(), groupId);

        List<Charge> generated = planning.planMonth(groupId, month);
        Set<UUID> alreadyIssued = listChargesPort.findByGroupAndMonth(groupId, month).stream()
                .filter(charge -> charge.adjustsChargeId() == null)
                .map(Charge::memberId)
                .collect(Collectors.toSet());
        List<Charge> toSave = generated.stream()
                .filter(charge -> !alreadyIssued.contains(charge.memberId()))
                .toList();

        if (!toSave.isEmpty()) {
            saveChargePort.saveAll(toSave);
        }

        BigDecimal totalCreated = toSave.stream().map(Charge::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new GenerateMonthChargesResult(month, toSave.size(), generated.size() - toSave.size(), totalCreated);
    }
}
