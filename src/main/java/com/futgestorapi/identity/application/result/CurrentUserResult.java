package com.futgestorapi.identity.application.result;

import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.UserId;

import java.util.List;

public record CurrentUserResult(UserId userId, Email email, String fullName, List<GroupMembership> memberships) {
}
