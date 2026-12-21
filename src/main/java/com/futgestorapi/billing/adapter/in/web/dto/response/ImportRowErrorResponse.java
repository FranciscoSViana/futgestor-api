package com.futgestorapi.billing.adapter.in.web.dto.response;

public record ImportRowErrorResponse(int line, String code, String message) {
}
