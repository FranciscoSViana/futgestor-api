package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.BillingSettings;

public interface SaveBillingSettingsPort {

    BillingSettings save(BillingSettings settings);
}
