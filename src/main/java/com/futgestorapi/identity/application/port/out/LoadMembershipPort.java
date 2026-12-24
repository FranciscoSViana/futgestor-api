package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Optional;

public interface LoadMembershipPort {

    Optional<GroupMembership> find(UserId userId, GroupId groupId);

    boolean existsActiveMemberWithEmail(GroupId groupId, Email email);
}
