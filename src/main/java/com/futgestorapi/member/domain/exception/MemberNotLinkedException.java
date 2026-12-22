package com.futgestorapi.member.domain.exception;

import com.futgestorapi.shared.domain.exception.NotFoundException;

public class MemberNotLinkedException extends NotFoundException {

    public MemberNotLinkedException() {
        super("MEMBER_NOT_LINKED", "Sua conta ainda não está vinculada a um cadastro de membro.");
    }
}
