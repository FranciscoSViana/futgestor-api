package com.futgestorapi.identity.application.result;

import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.domain.model.GroupId;

public record AcceptInvitationResult(UserId userId, GroupId groupId, GroupRole role) {
}
