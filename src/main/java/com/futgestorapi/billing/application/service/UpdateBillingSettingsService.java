package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.UpdateBillingSettingsCommand;
import com.futgestorapi.billing.application.port.in.UpdateBillingSettingsUseCase;
import com.futgestorapi.billing.application.port.out.LoadBillingSettingsPort;
import com.futgestorapi.billing.application.port.out.SaveBillingSettingsPort;
import com.futgestorapi.billing.domain.model.BillingSettings;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UpdateBillingSettingsService implements UpdateBillingSettingsUseCase {

    private final ManagerAccess managerAccess;
    private final LoadBillingSettingsPort loadSettingsPort;
    private final SaveBillingSettingsPort saveSettingsPort;

    public UpdateBillingSettingsService(
            ManagerAccess managerAccess,
            LoadBillingSettingsPort loadSettingsPort,
            SaveBillingSettingsPort saveSettingsPort) {
        this.managerAccess = managerAccess;
        this.loadSettingsPort = loadSettingsPort;
        this.saveSettingsPort = saveSettingsPort;
    }

    @Override
    public void execute(UpdateBillingSettingsCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        BillingSettings current = loadSettingsPort.findByGroup(command.groupId())
                .orElseGet(() -> BillingSettings.defaults(command.groupId()));
        saveSettingsPort.save(current.withDueDay(command.dueDay()));
    }
}
