package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.IssueEventChargesCommand;
import com.futgestorapi.billing.application.result.IssueEventChargesResult;

/**
 * Porta pública do billing para o módulo de eventos.
 */
public interface IssueEventChargesUseCase {

    IssueEventChargesResult execute(IssueEventChargesCommand command);
}
