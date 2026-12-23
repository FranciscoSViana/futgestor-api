package com.futgestorapi.member.domain.exception;

import com.futgestorapi.shared.domain.exception.ConflictException;

public class AccountAlreadyLinkedException extends ConflictException {

    public AccountAlreadyLinkedException() {
        super("ACCOUNT_ALREADY_LINKED", "Sua conta já está vinculada a outro cadastro neste grupo.");
    }
}
