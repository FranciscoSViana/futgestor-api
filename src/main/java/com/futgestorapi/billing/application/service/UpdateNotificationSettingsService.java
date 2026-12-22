package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.UpdateNotificationSettingsCommand;
import com.futgestorapi.billing.application.port.in.UpdateNotificationSettingsUseCase;
import com.futgestorapi.billing.application.port.out.SaveNotificationSettingsPort;
import com.futgestorapi.billing.application.result.NotificationSettingsResult;
import com.futgestorapi.billing.domain.model.NotificationSettings;
import com.futgestorapi.billing.domain.model.ReminderOffsets;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Grava a configuração de lembretes do grupo, substituindo a anterior. Só para gestor.
 */
@Service
@Transactional
public class UpdateNotificationSettingsService implements UpdateNotificationSettingsUseCase {

    private final ManagerAccess managerAccess;
    private final SaveNotificationSettingsPort savePort;

    public UpdateNotificationSettingsService(ManagerAccess managerAccess, SaveNotificationSettingsPort savePort) {
        this.managerAccess = managerAccess;
        this.savePort = savePort;
    }

    @Override
    public NotificationSettingsResult execute(UpdateNotificationSettingsCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        NotificationSettings settings = new NotificationSettings(
                command.groupId(), command.groupMessageEnabled(), command.individualMessageEnabled(),
                command.emailEnabled(), command.smsEnabled(), new ReminderOffsets(command.reminderOffsets()),
                command.groupTemplate(), command.individualTemplate(), Instant.now(), command.requestedBy());
        return NotificationSettingsResult.from(savePort.save(settings), true);
    }
}
