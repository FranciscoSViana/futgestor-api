package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.Invitation;

public interface SaveInvitationPort {

    Invitation save(Invitation invitation);
}
