package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.ConflictException;

public class MemberAlreadyInGroupException extends ConflictException {

    public MemberAlreadyInGroupException() {
        super("MEMBER_ALREADY_IN_GROUP", "Esta pessoa já faz parte do grupo.");
    }
}
