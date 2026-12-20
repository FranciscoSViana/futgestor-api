package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.ConflictException;

public class InvitationAlreadyUsedException extends ConflictException {

    public InvitationAlreadyUsedException() {
        super("INVITATION_ALREADY_USED", "Este convite já foi utilizado ou cancelado.");
    }
}
