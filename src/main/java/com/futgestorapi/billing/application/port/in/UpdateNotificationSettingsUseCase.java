package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.UpdateNotificationSettingsCommand;
import com.futgestorapi.billing.application.result.NotificationSettingsResult;

public interface UpdateNotificationSettingsUseCase {

    NotificationSettingsResult execute(UpdateNotificationSettingsCommand command);
}
