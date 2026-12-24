package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.UserAccount;

public interface SaveUserPort {

    UserAccount save(UserAccount account);
}
