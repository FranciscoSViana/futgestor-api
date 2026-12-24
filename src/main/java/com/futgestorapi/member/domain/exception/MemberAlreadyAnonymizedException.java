package com.futgestorapi.member.domain.exception;

import com.futgestorapi.shared.domain.exception.ConflictException;

public class MemberAlreadyAnonymizedException extends ConflictException {

    public MemberAlreadyAnonymizedException() {
        super("MEMBER_ALREADY_ANONYMIZED", "Este membro já foi anonimizado.");
    }
}
