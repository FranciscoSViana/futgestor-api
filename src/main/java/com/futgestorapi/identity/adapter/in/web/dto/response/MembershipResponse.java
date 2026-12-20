package com.futgestorapi.identity.adapter.in.web.dto.response;

import java.util.UUID;

public record MembershipResponse(UUID groupId, String role) {
}
