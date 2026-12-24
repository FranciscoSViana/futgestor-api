package com.futgestorapi.member.application.result;

import java.time.Instant;
import java.util.UUID;

public record AnonymizeMemberResult(UUID memberId, Instant anonymizedAt) {
}
