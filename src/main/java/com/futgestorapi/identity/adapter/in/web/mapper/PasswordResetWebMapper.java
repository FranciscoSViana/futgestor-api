package com.futgestorapi.identity.adapter.in.web.mapper;

import com.futgestorapi.identity.adapter.in.web.dto.request.ConfirmPasswordResetRequest;
import com.futgestorapi.identity.adapter.in.web.dto.request.IssuePasswordResetRequest;
import com.futgestorapi.identity.adapter.in.web.dto.request.RequestPasswordResetRequest;
import com.futgestorapi.identity.adapter.in.web.dto.response.PasswordResetIssuedResponse;
import com.futgestorapi.identity.application.command.ConfirmPasswordResetCommand;
import com.futgestorapi.identity.application.command.IssuePasswordResetCommand;
import com.futgestorapi.identity.application.command.RequestPasswordResetCommand;
import com.futgestorapi.identity.application.result.PasswordResetIssuedResult;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.RecoveryChannel;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.UUID;

public final class PasswordResetWebMapper {

    private PasswordResetWebMapper() {
    }

    /**
     * O pedido da própria pessoa é sempre por e-mail; WhatsApp e Telegram entram aqui quando houver o adaptador e o
     * consentimento por canal.
     */
    public static RequestPasswordResetCommand toCommand(RequestPasswordResetRequest request) {
        return new RequestPasswordResetCommand(new Email(request.email().trim()), RecoveryChannel.EMAIL);
    }

    public static ConfirmPasswordResetCommand toCommand(ConfirmPasswordResetRequest request) {
        return new ConfirmPasswordResetCommand(request.token().trim(), request.password());
    }

    public static IssuePasswordResetCommand toCommand(
            IssuePasswordResetRequest request, GroupId groupId, String requesterEmail, UUID memberId) {
        RecoveryChannel channel = request == null || request.channel() == null
                ? RecoveryChannel.MANUAL
                : RecoveryChannel.valueOf(request.channel());
        return new IssuePasswordResetCommand(groupId, requesterEmail, memberId, channel);
    }

    public static PasswordResetIssuedResponse toResponse(PasswordResetIssuedResult result) {
        return new PasswordResetIssuedResponse(
                result.channel().name(), result.delivered(), result.token(), result.expiresAt());
    }
}
