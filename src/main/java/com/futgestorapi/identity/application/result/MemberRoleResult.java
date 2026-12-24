package com.futgestorapi.identity.application.result;

import com.futgestorapi.identity.domain.model.GroupRole;

import java.util.UUID;

public record MemberRoleResult(UUID memberId, GroupRole role) {
}
