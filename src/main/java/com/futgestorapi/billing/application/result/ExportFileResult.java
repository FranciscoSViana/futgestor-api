package com.futgestorapi.billing.application.result;

/**
 * Arquivo pronto para download. {@code contentType} já inclui o charset quando é texto.
 */
public record ExportFileResult(String fileName, String contentType, byte[] content) {
}
