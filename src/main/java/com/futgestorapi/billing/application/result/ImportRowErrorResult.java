package com.futgestorapi.billing.application.result;

/**
 * {@code line} é o número da linha no arquivo (1 = cabeçalho); 0 quando o erro é do arquivo como um todo.
 */
public record ImportRowErrorResult(int line, String code, String message) {
}
