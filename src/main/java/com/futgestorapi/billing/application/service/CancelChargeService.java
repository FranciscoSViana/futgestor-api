package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.CancelChargeCommand;
import com.futgestorapi.billing.application.port.in.CancelChargeUseCase;
import com.futgestorapi.billing.application.port.out.LoadChargePort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.result.CancelChargeResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.ChargeId;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CancelChargeService implements CancelChargeUseCase {

    private final ManagerAccess managerAccess;
    private final LoadChargePort loadChargePort;
    private final SaveChargePort saveChargePort;
    private final MonthClosureGuardService monthGuard; // NOVO

    public CancelChargeService(
            ManagerAccess managerAccess, LoadChargePort loadChargePort, SaveChargePort saveChargePort,
            MonthClosureGuardService monthGuard) { // NOVO
        this.managerAccess = managerAccess;
        this.loadChargePort = loadChargePort;
        this.saveChargePort = saveChargePort;
        this.monthGuard = monthGuard; // NOVO
    }

    @Override
    public CancelChargeResult execute(CancelChargeCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        Charge charge = loadChargePort
                .findByIdAndGroupForUpdate(new ChargeId(command.chargeId()), command.groupId())
                .orElseThrow(() -> new NotFoundException("CHARGE_NOT_FOUND", "Cobrança não encontrada."));
        monthGuard.requireOpen(command.groupId(), charge.month()); // NOVO
        if (charge.cancelled()) {
            throw new BusinessRuleException("CHARGE_ALREADY_CANCELLED", "A cobrança já está cancelada.");
        }
        if (charge.hasAnyPayment()) {
            throw new BusinessRuleException("CHARGE_HAS_PAYMENTS",
                    "Estorne os pagamentos e abates antes de cancelar a cobrança.");
        }
        Charge saved = saveChargePort.save(charge.cancel());
        return new CancelChargeResult(saved.id().value(), saved.status());
    }
}
