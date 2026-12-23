package com.futgestorapi.member.domain.exception;

import com.futgestorapi.shared.domain.exception.NotFoundException;

public class UserAccountNotFoundException extends NotFoundException {

    public UserAccountNotFoundException() {
        super("USER_ACCOUNT_NOT_FOUND", "Conta de acesso não encontrada.");
    }
}
