package com.futgestorapi.billing.application.result;

import java.math.BigDecimal;

public record IssueEventChargesResult(int chargesCreated, BigDecimal totalCharged) {
}
