package com.futgestorapi.identity.adapter.in.web.dto.response;

import java.util.UUID;

/**
 * groupSlug e groupName vêm nulos só quando o grupo está inativo (não dá para entrar nele).
 */
public record MembershipResponse(UUID groupId, String groupSlug, String groupName, String role) { // NOVO
}