package com.futgestorapi.member.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class InvalidMemberStatusTransitionException extends BusinessRuleException {

    public InvalidMemberStatusTransitionException(String message) {
        super("INVALID_MEMBER_STATUS_TRANSITION", message);
    }
}
