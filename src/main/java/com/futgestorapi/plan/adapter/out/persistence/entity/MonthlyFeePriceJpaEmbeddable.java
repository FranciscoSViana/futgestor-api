package com.futgestorapi.plan.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Valor da mensalidade a partir do primeiro dia de um mês.
 */
@Embeddable
public class MonthlyFeePriceJpaEmbeddable {

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    protected MonthlyFeePriceJpaEmbeddable() {
    }

    public MonthlyFeePriceJpaEmbeddable(LocalDate effectiveFrom, BigDecimal amount) {
        this.effectiveFrom = effectiveFrom;
        this.amount = amount;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
