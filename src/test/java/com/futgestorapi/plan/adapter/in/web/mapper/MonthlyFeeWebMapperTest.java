package com.futgestorapi.plan.adapter.in.web.mapper;

import com.futgestorapi.plan.adapter.in.web.dto.request.SetMonthlyFeeRequest;
import com.futgestorapi.plan.adapter.in.web.dto.response.MonthlyFeeResponse;
import com.futgestorapi.plan.application.command.SetMonthlyFeeCommand;
import com.futgestorapi.plan.application.result.MonthlyFeePriceResult;
import com.futgestorapi.plan.application.result.MonthlyFeeResult;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MonthlyFeeWebMapperTest {

    private final GroupId group = new GroupId(UUID.randomUUID());

    @Test
    void requestBecomesACommandAndMissingMonthStaysNull() {
        SetMonthlyFeeCommand withMonth = MonthlyFeeWebMapper.toCommand(
                group, new SetMonthlyFeeRequest("2027-01", new BigDecimal("70")), "gestor@it.test");
        SetMonthlyFeeCommand withoutMonth = MonthlyFeeWebMapper.toCommand(
                group, new SetMonthlyFeeRequest(null, new BigDecimal("70")), "gestor@it.test");

        assertThat(withMonth.effectiveFrom()).isEqualTo(YearMonth.of(2027, 1));
        assertThat(withMonth.amount()).isEqualTo(Money.of("70"));
        assertThat(withoutMonth.effectiveFrom()).isNull();
    }

    @Test
    void resultBecomesAResponseWithMonthsAsText() {
        MonthlyFeeResponse response = MonthlyFeeWebMapper.toResponse(new MonthlyFeeResult(
                new BigDecimal("70.00"),
                List.of(new MonthlyFeePriceResult(YearMonth.of(2026, 9), new BigDecimal("70.00")))));

        assertThat(response.currentFee()).isEqualByComparingTo("70.00");
        assertThat(response.history()).hasSize(1);
        assertThat(response.history().get(0).effectiveFrom()).isEqualTo("2026-09");
    }

    @Test
    void emptyPlanHasNoCurrentFee() {
        MonthlyFeeResponse response = MonthlyFeeWebMapper.toResponse(MonthlyFeeResult.empty());

        assertThat(response.currentFee()).isNull();
        assertThat(response.history()).isEmpty();
    }
}
