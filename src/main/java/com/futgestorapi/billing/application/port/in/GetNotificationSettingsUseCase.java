package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.GetNotificationSettingsCommand;
import com.futgestorapi.billing.application.result.NotificationSettingsResult;

public interface GetNotificationSettingsUseCase {

    NotificationSettingsResult execute(GetNotificationSettingsCommand command);
}
