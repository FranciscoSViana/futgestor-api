package com.futgestorapi.member.adapter.in.web.dto.request;

import com.futgestorapi.member.domain.model.MemberStatusAction;
import jakarta.validation.constraints.NotNull;

public record ChangeMemberStatusRequest(@NotNull MemberStatusAction action) {
}
