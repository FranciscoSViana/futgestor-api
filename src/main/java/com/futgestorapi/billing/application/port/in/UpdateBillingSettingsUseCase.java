package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.UpdateBillingSettingsCommand;

public interface UpdateBillingSettingsUseCase {

    void execute(UpdateBillingSettingsCommand command);
}
