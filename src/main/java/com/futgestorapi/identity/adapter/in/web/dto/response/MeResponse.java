package com.futgestorapi.identity.adapter.in.web.dto.response;

import java.util.List;
import java.util.UUID;

public record MeResponse(UUID userId, String email, String fullName, List<MembershipResponse> memberships) {
}
