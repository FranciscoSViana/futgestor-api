package com.futgestorapi.member.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class InvalidMemberDataException extends BusinessRuleException {

    public InvalidMemberDataException(String message) {
        super("INVALID_MEMBER_DATA", message);
    }
}
