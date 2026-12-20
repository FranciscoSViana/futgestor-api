package com.futgestorapi.member.adapter.in.web.dto.request;

import com.futgestorapi.member.domain.model.MemberPosition;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RegisterMemberRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @Size(max = 20) String phone,
        @NotNull MemberPosition position,
        LocalDate joinedOn,
        @Size(max = 500) String notes) {
}
