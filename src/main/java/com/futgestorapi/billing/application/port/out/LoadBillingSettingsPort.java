package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.BillingSettings;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;

public interface LoadBillingSettingsPort {

    Optional<BillingSettings> findByGroup(GroupId groupId);
}
