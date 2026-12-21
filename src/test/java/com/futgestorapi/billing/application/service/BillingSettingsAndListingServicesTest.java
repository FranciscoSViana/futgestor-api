package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.SetMemberMonthSettingCommand;
import com.futgestorapi.billing.application.command.UpdateBillingSettingsCommand;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.LoadBillingSettingsPort;
import com.futgestorapi.billing.application.port.out.SaveBillingSettingsPort;
import com.futgestorapi.billing.application.port.out.SaveMemberMonthSettingPort;
import com.futgestorapi.billing.application.result.ChargeResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.domain.model.BillableMemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.BillableMemberLookup;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class BillingSettingsAndListingServicesTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final YearMonth JAN = YearMonth.of(2027, 1);
    private static final String MANAGER = "gestor@web.test";

    private final ManagerAccess managerAccess = mock(ManagerAccess.class);

    // ---- listagem ----

    @Test
    void listingMapsTotalsAndOutstanding() {
        ListChargesPort listCharges = mock(ListChargesPort.class);
        UUID memberId = UUID.randomUUID();
        Charge charge = new Charge(ChargeId.newId(), GROUP, memberId, JAN, LocalDate.of(2027, 1, 10),
                List.of(new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade 01/2027", null, new BigDecimal("60.00"))),
                new BigDecimal("20.00"), false, null);
        when(listCharges.findByGroupAndMonth(GROUP, JAN)).thenReturn(List.of(charge));

        List<ChargeResult> results = new ListMonthChargesService(listCharges).execute(GROUP, JAN);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).total()).isEqualByComparingTo("60.00");
        assertThat(results.get(0).outstanding()).isEqualByComparingTo("40.00");
        assertThat(results.get(0).lines()).hasSize(1);
        assertThat(results.get(0).adjustsChargeId()).isNull();
    }

    @Test
    void listingOfEmptyMonthIsEmpty() {
        ListChargesPort listCharges = mock(ListChargesPort.class);
        when(listCharges.findByGroupAndMonth(GROUP, JAN)).thenReturn(List.of());

        assertThat(new ListMonthChargesService(listCharges).execute(GROUP, JAN)).isEmpty();
    }

    // ---- tratamento do mês por membro ----

    private final BillableMemberLookup memberLookup = mock(BillableMemberLookup.class);
    private final SaveMemberMonthSettingPort saveSetting = mock(SaveMemberMonthSettingPort.class);
    private final SetMemberMonthSettingService setSetting =
            new SetMemberMonthSettingService(managerAccess, memberLookup, saveSetting);

    private SetMemberMonthSettingCommand settingFor(UUID memberId) {
        return new SetMemberMonthSettingCommand(GROUP, JAN, memberId, MonthTreatment.EXEMPT, 15, null, MANAGER);
    }

    @Test
    void settingIsSavedForMemberOfTheGroup() {
        UUID memberId = UUID.randomUUID();
        when(memberLookup.findAllOf(GROUP)).thenReturn(
                List.of(new BillableMember(memberId, LocalDate.of(2020, 1, 1), false, BillableMemberStatus.ACTIVE)));

        setSetting.execute(settingFor(memberId));

        verify(saveSetting).save(
                org.mockito.ArgumentMatchers.eq(GROUP),
                org.mockito.ArgumentMatchers.eq(JAN),
                argThat(setting -> setting.memberId().equals(memberId)
                        && setting.treatment() == MonthTreatment.EXEMPT
                        && Integer.valueOf(15).equals(setting.dueDay())));
    }

    @Test
    void settingForMemberOutsideTheGroupIsRejected() {
        when(memberLookup.findAllOf(GROUP)).thenReturn(List.of());

        assertThatThrownBy(() -> setSetting.execute(settingFor(UUID.randomUUID())))
                .isInstanceOf(BusinessRuleException.class);

        verifyNoInteractions(saveSetting);
    }

    @Test
    void nonManagerCannotSetMemberMonthSetting() {
        doThrow(new IllegalStateException("não é gestor")).when(managerAccess).requireManager(MANAGER, GROUP);

        assertThatThrownBy(() -> setSetting.execute(settingFor(UUID.randomUUID())))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(memberLookup, saveSetting);
    }

    // ---- configuração do grupo ----

    private final LoadBillingSettingsPort loadSettings = mock(LoadBillingSettingsPort.class);
    private final SaveBillingSettingsPort saveSettings = mock(SaveBillingSettingsPort.class);
    private final UpdateBillingSettingsService updateSettings =
            new UpdateBillingSettingsService(managerAccess, loadSettings, saveSettings);

    @Test
    void groupDueDayIsUpdatedStartingFromDefaultsWhenThereIsNoRow() {
        when(loadSettings.findByGroup(GROUP)).thenReturn(Optional.empty());

        updateSettings.execute(new UpdateBillingSettingsCommand(GROUP, 15, MANAGER));

        verify(saveSettings).save(argThat(settings -> settings.dueDay() == 15 && settings.groupId().equals(GROUP)));
    }

    @Test
    void nonManagerCannotChangeGroupDueDay() {
        doThrow(new IllegalStateException("não é gestor")).when(managerAccess).requireManager(MANAGER, GROUP);

        assertThatThrownBy(() -> updateSettings.execute(new UpdateBillingSettingsCommand(GROUP, 15, MANAGER)))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(loadSettings, saveSettings);
    }

    @Test
    void invalidDueDayIsRejectedByTheDomain() {
        when(loadSettings.findByGroup(GROUP)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> updateSettings.execute(new UpdateBillingSettingsCommand(GROUP, 0, MANAGER)))
                .isInstanceOf(RuntimeException.class);

        verify(saveSettings, org.mockito.Mockito.never()).save(any());
    }
}
