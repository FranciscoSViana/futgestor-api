package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.ReverseLedgerEntryCommand;
import com.futgestorapi.billing.application.result.ReverseLedgerEntryResult;

public interface ReverseLedgerEntryUseCase {

    ReverseLedgerEntryResult execute(ReverseLedgerEntryCommand command);
}
