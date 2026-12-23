package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class RecoveryChannelUnavailableException extends BusinessRuleException {

    public RecoveryChannelUnavailableException() {
        super("RECOVERY_CHANNEL_UNAVAILABLE", "Este canal de envio não está disponível. Use outro canal ou copie o link.");
    }
}
