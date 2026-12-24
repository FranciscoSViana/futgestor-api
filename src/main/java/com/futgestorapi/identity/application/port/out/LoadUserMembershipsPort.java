package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.UserId;

import java.util.List;

public interface LoadUserMembershipsPort {

    List<GroupMembership> findActiveByUser(UserId userId);
}
