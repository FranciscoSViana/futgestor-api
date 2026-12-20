package com.futgestorapi.identity.application.port.in;

import com.futgestorapi.identity.application.result.CurrentUserResult;
import com.futgestorapi.identity.domain.model.Email;

public interface GetCurrentUserUseCase {

    CurrentUserResult execute(Email email);
}
