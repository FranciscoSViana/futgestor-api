package com.futgestorapi.plan.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class InvalidPlanStateException extends BusinessRuleException {

    public InvalidPlanStateException(String message) {
        super("INVALID_PLAN_STATE", message);
    }
}
