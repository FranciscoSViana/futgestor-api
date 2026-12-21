package com.futgestorapi.billing.adapter.in.web.dto.response;

import java.util.UUID;

public record CancelChargeResponse(UUID chargeId, String status) {
}
