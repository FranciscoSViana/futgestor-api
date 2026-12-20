package com.futgestorapi.plan.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class InvalidPlanDataException extends BusinessRuleException {

    public InvalidPlanDataException(String message) {
        super("INVALID_PLAN_DATA", message);
    }
}
