package com.futgestorapi.member.adapter.in.web.dto.response;

import java.time.Instant;
import java.util.UUID;

public record AnonymizeMemberResponse(UUID memberId, Instant anonymizedAt) {
}
