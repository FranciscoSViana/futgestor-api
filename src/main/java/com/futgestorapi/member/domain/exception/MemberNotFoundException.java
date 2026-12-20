package com.futgestorapi.member.domain.exception;

import com.futgestorapi.shared.domain.exception.NotFoundException;

public class MemberNotFoundException extends NotFoundException {

    public MemberNotFoundException() {
        super("MEMBER_NOT_FOUND", "Membro não encontrado.");
    }
}
