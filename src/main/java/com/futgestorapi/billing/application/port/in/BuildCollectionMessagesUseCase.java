package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.command.BuildCollectionMessagesCommand;
import com.futgestorapi.billing.application.result.CollectionMessagesResult;

public interface BuildCollectionMessagesUseCase {

    CollectionMessagesResult execute(BuildCollectionMessagesCommand command);
}
