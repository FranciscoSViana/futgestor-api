package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.ForbiddenException;

public class NotGroupManagerException extends ForbiddenException {

    public NotGroupManagerException() {
        super("NOT_GROUP_MANAGER", "Apenas gestores do grupo podem realizar esta operação.");
    }
}
