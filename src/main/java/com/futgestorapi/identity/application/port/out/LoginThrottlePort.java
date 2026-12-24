package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.Email;

public interface LoginThrottlePort {

    boolean isLocked(Email email);

    void recordFailure(Email email);

    void reset(Email email);
}
