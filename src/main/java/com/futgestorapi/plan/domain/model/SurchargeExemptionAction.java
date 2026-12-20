package com.futgestorapi.plan.domain.model;

import java.util.UUID;

public enum SurchargeExemptionAction {
    EXEMPT,
    REMOVE;

    public Surcharge applyTo(Surcharge surcharge, UUID memberId) {
        return switch (this) {
            case EXEMPT -> surcharge.exempt(memberId);
            case REMOVE -> surcharge.removeExemption(memberId);
        };
    }
}
