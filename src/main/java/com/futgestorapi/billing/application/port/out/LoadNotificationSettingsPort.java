package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.NotificationSettings;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;

public interface LoadNotificationSettingsPort {

    Optional<NotificationSettings> findByGroup(GroupId groupId);
}
