package com.futgestorapi.member.domain.exception;

import com.futgestorapi.shared.domain.exception.ConflictException;

public class MemberAlreadyLinkedException extends ConflictException {

    public MemberAlreadyLinkedException() {
        super("MEMBER_ALREADY_LINKED", "Este membro já está vinculado a outra conta.");
    }
}
