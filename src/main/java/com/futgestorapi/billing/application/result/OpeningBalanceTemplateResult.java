package com.futgestorapi.billing.application.result;

/**
 * Arquivo pronto para download: UTF-8 com BOM, que o Excel pt-BR abre direto.
 */
public record OpeningBalanceTemplateResult(String fileName, byte[] content, int memberCount) {
}
