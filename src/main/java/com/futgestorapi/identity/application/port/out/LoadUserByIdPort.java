package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.domain.model.UserId;

import java.util.Optional;

public interface LoadUserByIdPort {

    Optional<UserAccount> findById(UserId id);
}
