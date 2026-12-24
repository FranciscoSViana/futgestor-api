package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.UserAccount;

import java.util.Optional;

public interface LoadUserPort {

    Optional<UserAccount> findByEmail(Email email);
}
