package com.futgestorapi.billing.application.command;

import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;
import java.util.Objects;

/**
 * {@code confirm} falso só valida (prévia). Verdadeiro grava, desde que {@code expectedSha256} seja o hash do arquivo
 * visto na prévia.
 */
public record ImportOpeningBalancesCommand(
        GroupId groupId, LocalDate cutoffDate, byte[] content, boolean confirm, String expectedSha256,
        String requestedBy) {

    public ImportOpeningBalancesCommand {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(cutoffDate, "cutoffDate");
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(requestedBy, "requestedBy");
    }

    @Override
    public String toString() {
        return "ImportOpeningBalancesCommand[cutoffDate=" + cutoffDate + ", confirm=" + confirm
                + ", bytes=" + content.length + "]";
    }
}
