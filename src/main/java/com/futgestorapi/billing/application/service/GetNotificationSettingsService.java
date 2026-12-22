package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GetNotificationSettingsCommand;
import com.futgestorapi.billing.application.port.in.GetNotificationSettingsUseCase;
import com.futgestorapi.billing.application.port.out.LoadNotificationSettingsPort;
import com.futgestorapi.billing.application.result.NotificationSettingsResult;
import com.futgestorapi.billing.domain.model.NotificationSettings;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Configuração de lembretes do grupo, ou o padrão enquanto o gestor não gravar nada. Só para gestor.
 */
@Service
@Transactional(readOnly = true)
public class GetNotificationSettingsService implements GetNotificationSettingsUseCase {

    private final ManagerAccess managerAccess;
    private final LoadNotificationSettingsPort loadPort;

    public GetNotificationSettingsService(ManagerAccess managerAccess, LoadNotificationSettingsPort loadPort) {
        this.managerAccess = managerAccess;
        this.loadPort = loadPort;
    }

    @Override
    public NotificationSettingsResult execute(GetNotificationSettingsCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        Optional<NotificationSettings> saved = loadPort.findByGroup(command.groupId());
        return NotificationSettingsResult.from(
                saved.orElseGet(() -> NotificationSettings.defaults(command.groupId())), saved.isPresent());
    }
}
