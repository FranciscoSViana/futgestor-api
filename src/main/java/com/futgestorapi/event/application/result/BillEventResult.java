package com.futgestorapi.event.application.result;

import java.math.BigDecimal;

public record BillEventResult(int chargesCreated, BigDecimal totalCharged) {
}
