package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.GroupMembership;

public interface SaveMembershipPort {

    GroupMembership save(GroupMembership membership);
}
