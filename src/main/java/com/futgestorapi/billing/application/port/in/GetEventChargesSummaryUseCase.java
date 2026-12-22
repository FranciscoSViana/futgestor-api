package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.GetEventChargesSummaryCommand;
import com.futgestorapi.billing.application.result.EventChargesSummaryResult;

/**
 * Porta pública do billing para o módulo de eventos.
 */
public interface GetEventChargesSummaryUseCase {

    EventChargesSummaryResult execute(GetEventChargesSummaryCommand command);
}
