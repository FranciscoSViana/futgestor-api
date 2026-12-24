package com.futgestorapi.identity.adapter.in.web.dto.response;

import java.util.UUID;

public record MemberRoleResponse(UUID memberId, String role) {
}
