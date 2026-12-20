package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.NotFoundException;

public class InvitationNotFoundException extends NotFoundException {

    public InvitationNotFoundException() {
        super("INVITATION_NOT_FOUND", "Convite inválido ou inexistente.");
    }
}
