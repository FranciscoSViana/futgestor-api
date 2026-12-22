package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.BuildCollectionMessagesCommand;
import com.futgestorapi.billing.application.command.GetNotificationSettingsCommand;
import com.futgestorapi.billing.application.command.UpdateNotificationSettingsCommand;
import com.futgestorapi.billing.application.port.out.ListOverdueChargesPort;
import com.futgestorapi.billing.application.port.out.LoadNotificationSettingsPort;
import com.futgestorapi.billing.application.port.out.SaveNotificationSettingsPort;
import com.futgestorapi.billing.application.result.CollectionMessagesResult;
import com.futgestorapi.billing.application.result.NotificationSettingsResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationServicesTest {

    private static final String MANAGER = "gestor@web.test";
    private static final LocalDate TODAY = LocalDate.of(2027, 2, 10);

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LoadNotificationSettingsPort load = mock(LoadNotificationSettingsPort.class);
    private final SaveNotificationSettingsPort save = mock(SaveNotificationSettingsPort.class);
    private final ListOverdueChargesPort charges = mock(ListOverdueChargesPort.class);
    private final MemberDirectoryLookup directory = mock(MemberDirectoryLookup.class);

    private final GetNotificationSettingsService get = new GetNotificationSettingsService(managerAccess, load);
    private final UpdateNotificationSettingsService update = new UpdateNotificationSettingsService(managerAccess, save);
    private final BuildCollectionMessagesService build =
            new BuildCollectionMessagesService(managerAccess, load, charges, directory);

    private Charge fee(UUID member, LocalDate due, String amount) {
        return Charge.issue(group, member, YearMonth.of(2027, 1), due,
                List.of(ChargeLine.monthlyFee("Mensalidade", new BigDecimal(amount))));
    }

    private NotificationSettings settings(boolean groupOn, boolean individualOn) {
        return new NotificationSettings(group, groupOn, individualOn, false, false, ReminderOffsets.DEFAULT,
                null, null, Instant.now(), MANAGER);
    }

    private BuildCollectionMessagesCommand command(NotificationScope scope, boolean allOverdue) {
        return new BuildCollectionMessagesCommand(group, scope, TODAY, null, allOverdue, MANAGER);
    }

    @Test
    void withNothingSavedTheDefaultsAreReturnedAsNotCustomized() {
        when(load.findByGroup(group)).thenReturn(Optional.empty());

        NotificationSettingsResult result = get.execute(new GetNotificationSettingsCommand(group, MANAGER));

        assertThat(result.customized()).isFalse();
        assertThat(result.updatedAt()).isNull();
        assertThat(result.reminderOffsets()).containsExactly(-3, 0, 5);
        assertThat(result.groupMessageEnabled()).isTrue();
        verify(managerAccess).requireManager(MANAGER, group);
    }

    @Test
    void updateNormalizesAndSavesTheSettings() {
        when(save.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        NotificationSettingsResult result = update.execute(new UpdateNotificationSettingsCommand(
                group, true, true, false, true, List.of(7, 0, 7), "  ", "Oi {nome}, {valor}", MANAGER));

        ArgumentCaptor<NotificationSettings> captor = ArgumentCaptor.forClass(NotificationSettings.class);
        verify(save).save(captor.capture());
        assertThat(captor.getValue().offsets().values()).containsExactly(0, 7);
        assertThat(captor.getValue().groupTemplate()).isNull();
        assertThat(captor.getValue().updatedBy()).isEqualTo(MANAGER);
        assertThat(result.customized()).isTrue();
        assertThat(result.individualTemplate()).isEqualTo("Oi {nome}, {valor}");
        assertThat(result.smsEnabled()).isTrue();
    }

    @Test
    void theGroupMessageHasTheTotalAndNoNames() {
        when(load.findByGroup(group)).thenReturn(Optional.of(settings(true, true)));
        when(directory.findAllOf(group)).thenReturn(List.of(new MemberName(ana, "Ana Souza"), new MemberName(bruno, "Bruno Lima")));
        when(charges.findDueBefore(any(), any())).thenReturn(List.of(
                fee(ana, TODAY.plusDays(3), "70"), fee(bruno, TODAY.minusDays(5), "100")));

        CollectionMessagesResult result = build.execute(command(NotificationScope.GROUP, false));

        assertThat(result.memberCount()).isEqualTo(2);
        assertThat(result.totalOutstanding()).isEqualByComparingTo("170.00");
        assertThat(result.groupMessage()).contains("2 cobrança(s)").contains("R$ 170,00")
                .doesNotContain("Ana").doesNotContain("Bruno");
        assertThat(result.individualMessages()).isEmpty();
    }

    @Test
    void individualMessagesAreSortedByNameAndCarryTheirOwnAmounts() {
        when(load.findByGroup(group)).thenReturn(Optional.of(settings(true, true)));
        when(directory.findAllOf(group)).thenReturn(List.of(new MemberName(ana, "Ana Souza"), new MemberName(bruno, "Bruno Lima")));
        when(charges.findDueBefore(any(), any())).thenReturn(List.of(
                fee(bruno, TODAY.minusDays(5), "100"), fee(ana, TODAY.plusDays(3), "70")));

        CollectionMessagesResult result = build.execute(command(NotificationScope.INDIVIDUAL, false));

        assertThat(result.groupMessage()).isNull();
        assertThat(result.individualMessages()).hasSize(2);
        assertThat(result.individualMessages().get(0).memberName()).isEqualTo("Ana Souza");
        assertThat(result.individualMessages().get(0).text())
                .contains("Ana Souza").contains("R$ 70,00").contains("13/02/2027");
        assertThat(result.individualMessages().get(1).text()).contains("R$ 100,00");
    }

    @Test
    void anExplicitOffsetOverridesTheConfiguredOnesAndAllOverdueIgnoresThem() {
        when(load.findByGroup(group)).thenReturn(Optional.of(settings(true, true)));
        when(charges.findDueBefore(any(), any())).thenReturn(List.of(
                fee(ana, TODAY.minusDays(1), "70"), fee(bruno, TODAY.minusDays(30), "70")));

        CollectionMessagesResult onlyOneDay = build.execute(new BuildCollectionMessagesCommand(
                group, NotificationScope.ALL, TODAY, List.of(1), false, MANAGER));
        CollectionMessagesResult everyone = build.execute(command(NotificationScope.ALL, true));

        assertThat(onlyOneDay.memberCount()).isEqualTo(1);
        assertThat(onlyOneDay.offsets()).containsExactly(1);
        assertThat(everyone.memberCount()).isEqualTo(2);
        assertThat(everyone.allOverdue()).isTrue();
    }

    @Test
    void aDisabledChannelIsRejectedWhenAskedAloneAndSilentlySkippedInAll() {
        when(load.findByGroup(group)).thenReturn(Optional.of(settings(true, false)));
        when(charges.findDueBefore(any(), any())).thenReturn(List.of(fee(ana, TODAY, "70")));
        when(directory.findAllOf(group)).thenReturn(List.of(new MemberName(ana, "Ana Souza")));

        assertThatThrownBy(() -> build.execute(command(NotificationScope.INDIVIDUAL, false)))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("NOTIFICATION_CHANNEL_DISABLED"));
        CollectionMessagesResult all = build.execute(command(NotificationScope.ALL, false));

        assertThat(all.groupMessage()).isNotNull();
        assertThat(all.individualMessages()).isEmpty();
    }

    @Test
    void withNobodyToRemindThereIsNoGroupMessage() {
        when(load.findByGroup(group)).thenReturn(Optional.of(settings(true, true)));

        CollectionMessagesResult result = build.execute(command(NotificationScope.ALL, false));

        assertThat(result.groupMessage()).isNull();
        assertThat(result.memberCount()).isZero();
        assertThat(result.totalOutstanding()).isEqualByComparingTo("0.00");
    }

    @Test
    void aNonManagerIsBlockedBeforeAnyReadOrWrite() {
        doThrow(new IllegalStateException("sem acesso")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> get.execute(new GetNotificationSettingsCommand(group, "intruso")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> update.execute(new UpdateNotificationSettingsCommand(
                group, true, true, true, true, List.of(0), null, null, "intruso")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> build.execute(command(NotificationScope.ALL, false)))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(load, save, charges, directory);
    }
}
