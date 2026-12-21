package com.futgestorapi.billing.adapter.in.web.mapper;

import com.futgestorapi.billing.adapter.in.web.dto.request.RegenerateMonthChargesRequest;
import com.futgestorapi.billing.adapter.in.web.dto.request.SetMemberMonthSettingRequest;
import com.futgestorapi.billing.adapter.in.web.dto.response.ChargeResponse;
import com.futgestorapi.billing.application.command.GenerateMonthChargesCommand;
import com.futgestorapi.billing.application.command.RegenerateMonthChargesCommand;
import com.futgestorapi.billing.application.command.SetMemberMonthSettingCommand;
import com.futgestorapi.billing.application.result.ChargeLineResult;
import com.futgestorapi.billing.application.result.ChargeResult;
import com.futgestorapi.billing.domain.model.ChargeKind;
import com.futgestorapi.billing.domain.model.ChargeStatus;
import com.futgestorapi.billing.domain.model.MonthTreatment;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BillingWebMapperTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final String MANAGER = "gestor@web.test";

    @Test
    void generateCommandParsesTheMonth() {
        GenerateMonthChargesCommand command = BillingWebMapper.toGenerateCommand(GROUP, "2027-01", MANAGER);

        assertThat(command.month()).isEqualTo(YearMonth.of(2027, 1));
        assertThat(command.groupId()).isEqualTo(GROUP);
        assertThat(command.requestedBy()).isEqualTo(MANAGER);
    }

    @Test
    void regenerateCommandCarriesTheManagerChoice() {
        LocalDate due = LocalDate.of(2027, 1, 20);

        RegenerateMonthChargesCommand command = BillingWebMapper.toRegenerateCommand(
                GROUP, "2027-01", new RegenerateMonthChargesRequest(true, due), MANAGER);

        assertThat(command.chargeDifference()).isTrue();
        assertThat(command.adjustmentDueDate()).isEqualTo(due);
        assertThat(command.month()).isEqualTo(YearMonth.of(2027, 1));
    }

    @Test
    void settingCommandCarriesTreatmentAndOptionalFields() {
        UUID memberId = UUID.randomUUID();

        SetMemberMonthSettingCommand command = BillingWebMapper.toSettingCommand(
                GROUP, "2027-02", memberId,
                new SetMemberMonthSettingRequest(MonthTreatment.EXEMPT, 15, null), MANAGER);

        assertThat(command.memberId()).isEqualTo(memberId);
        assertThat(command.treatment()).isEqualTo(MonthTreatment.EXEMPT);
        assertThat(command.dueDay()).isEqualTo(15);
        assertThat(command.billableDays()).isNull();
        assertThat(command.month()).isEqualTo(YearMonth.of(2027, 2));
    }

    @Test
    void chargeResponseFormatsMonthAndEnums() {
        ChargeStatus status = ChargeStatus.values()[0];
        UUID id = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        ChargeResult result = new ChargeResult(
                id, memberId, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 10),
                List.of(new ChargeLineResult(ChargeKind.MONTHLY_FEE, "Mensalidade 01/2027", new BigDecimal("70.00"))),
                new BigDecimal("70.00"), new BigDecimal("0.00"), new BigDecimal("70.00"), status, null);

        ChargeResponse response = BillingWebMapper.toResponse(result);

        assertThat(response.month()).isEqualTo("2027-01");
        assertThat(response.status()).isEqualTo(status.name());
        assertThat(response.lines()).hasSize(1);
        assertThat(response.lines().get(0).kind()).isEqualTo("MONTHLY_FEE");
        assertThat(response.adjustsChargeId()).isNull();
        assertThat(response.id()).isEqualTo(id);
    }
}
