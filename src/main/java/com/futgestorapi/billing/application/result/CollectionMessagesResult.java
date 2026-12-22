package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * {@code groupMessage} é nulo quando o canal está desligado, não foi pedido ou não há ninguém a lembrar.
 */
public record CollectionMessagesResult(
        LocalDate asOf, List<Integer> offsets, boolean allOverdue, int memberCount, BigDecimal totalOutstanding,
        String groupMessage, List<CollectionMessageResult> individualMessages) {

    public CollectionMessagesResult {
        offsets = List.copyOf(offsets);
        individualMessages = List.copyOf(individualMessages);
    }
}
