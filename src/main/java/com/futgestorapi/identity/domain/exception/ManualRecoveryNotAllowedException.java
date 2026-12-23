package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class ManualRecoveryNotAllowedException extends BusinessRuleException {

    public ManualRecoveryNotAllowedException() {
        super("MANUAL_RECOVERY_NOT_ALLOWED", "Para esta conta o link só pode ser enviado direto ao titular. Escolha um canal de envio.");
    }
}
