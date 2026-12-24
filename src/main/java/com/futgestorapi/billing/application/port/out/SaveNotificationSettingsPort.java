package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.NotificationSettings;

public interface SaveNotificationSettingsPort {

    NotificationSettings save(NotificationSettings settings);
}
