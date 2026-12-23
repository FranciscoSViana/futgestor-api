package com.futgestorapi.member.application.command;

import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;

/**
 * {@code requestedBy} é a conta logada: é ela que será vinculada ao cadastro {@code memberId}.
 */
public record LinkMyAccountCommand(GroupId groupId, MemberId memberId, String requestedBy) {
}
