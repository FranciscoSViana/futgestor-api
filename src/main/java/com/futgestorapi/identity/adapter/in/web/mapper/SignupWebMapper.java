package com.futgestorapi.identity.adapter.in.web.mapper;

import com.futgestorapi.identity.adapter.in.web.dto.request.ConfirmSignupRequest;
import com.futgestorapi.identity.adapter.in.web.dto.request.CreateSignupRequest;
import com.futgestorapi.identity.adapter.in.web.dto.response.ConfirmSignupResponse;
import com.futgestorapi.identity.application.command.ConfirmSignupCommand;
import com.futgestorapi.identity.application.command.RequestSignupCommand;
import com.futgestorapi.identity.application.result.ConfirmSignupResult;
import com.futgestorapi.identity.domain.model.Email;

public final class SignupWebMapper {

    private SignupWebMapper() {
    }

    public static RequestSignupCommand toCommand(CreateSignupRequest request, String clientIp) {
        return new RequestSignupCommand(
                request.fullName().strip(),
                new Email(request.email().trim()),
                request.password(),
                request.groupName().strip(),
                Boolean.TRUE.equals(request.acceptedTerms()),
                clientIp);
    }

    public static ConfirmSignupCommand toCommand(ConfirmSignupRequest request) {
        return new ConfirmSignupCommand(request.token().trim());
    }

    public static ConfirmSignupResponse toResponse(ConfirmSignupResult result) {
        return new ConfirmSignupResponse(result.groupSlug(), result.groupName());
    }
}
