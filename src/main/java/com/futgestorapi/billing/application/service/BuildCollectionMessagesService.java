package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.BuildCollectionMessagesCommand;
import com.futgestorapi.billing.application.port.in.BuildCollectionMessagesUseCase;
import com.futgestorapi.billing.application.port.out.ListOverdueChargesPort;
import com.futgestorapi.billing.application.port.out.LoadNotificationSettingsPort;
import com.futgestorapi.billing.application.result.CollectionMessageResult;
import com.futgestorapi.billing.application.result.CollectionMessagesResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Collator;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Monta os textos de cobrança para o gestor copiar e enviar: uma mensagem do grupo (sem nomes) e uma por membro.
 * Não envia nada e não grava nada. Só para gestor.
 */
@Service
@Transactional(readOnly = true)
public class BuildCollectionMessagesService implements BuildCollectionMessagesUseCase {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private final ManagerAccess managerAccess;
    private final LoadNotificationSettingsPort settingsPort;
    private final ListOverdueChargesPort chargesPort;
    private final MemberDirectoryLookup memberDirectory;

    public BuildCollectionMessagesService(
            ManagerAccess managerAccess, LoadNotificationSettingsPort settingsPort,
            ListOverdueChargesPort chargesPort, MemberDirectoryLookup memberDirectory) {
        this.managerAccess = managerAccess;
        this.settingsPort = settingsPort;
        this.chargesPort = chargesPort;
        this.memberDirectory = memberDirectory;
    }

    @Override
    public CollectionMessagesResult execute(BuildCollectionMessagesCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        NotificationSettings settings = settingsPort.findByGroup(command.groupId())
                .orElseGet(() -> NotificationSettings.defaults(command.groupId()));
        NotificationScope scope = command.scope() != null ? command.scope() : NotificationScope.ALL;
        requireChannelEnabled(scope, settings);

        LocalDate asOf = command.asOf() != null ? command.asOf() : LocalDate.now(ZONE);
        ReminderOffsets offsets = command.offsets() != null && !command.offsets().isEmpty()
                ? new ReminderOffsets(command.offsets())
                : settings.offsets();
        List<Charge> charges = chargesPort.findDueBefore(command.groupId(), asOf.plusDays(-ReminderOffsets.MIN + 1L));
        List<MemberReminder> reminders = command.allOverdue()
                ? ReminderPlanner.planAllOverdue(charges, asOf)
                : ReminderPlanner.plan(charges, asOf, offsets);

        BigDecimal total = reminders.stream().map(MemberReminder::outstanding)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        int chargeCount = reminders.stream().mapToInt(MemberReminder::charges).sum();

        boolean wantGroup = scope != NotificationScope.INDIVIDUAL && settings.groupMessageEnabled();
        boolean wantIndividual = scope != NotificationScope.GROUP && settings.individualMessageEnabled();

        String groupMessage = wantGroup && !reminders.isEmpty()
                ? MessageTemplates.render(settings.effectiveGroupTemplate(), Map.of(
                "total", PtBrFormat.currency(total), "quantidade", String.valueOf(chargeCount)))
                : null;
        List<CollectionMessageResult> individual = wantIndividual
                ? individualMessages(command, settings, reminders)
                : List.of();
        return new CollectionMessagesResult(
                asOf, offsets.values(), command.allOverdue(), reminders.size(), total, groupMessage, individual);
    }

    private static void requireChannelEnabled(NotificationScope scope, NotificationSettings settings) {
        if (scope == NotificationScope.GROUP && !settings.groupMessageEnabled()
                || scope == NotificationScope.INDIVIDUAL && !settings.individualMessageEnabled()) {
            throw new BusinessRuleException("NOTIFICATION_CHANNEL_DISABLED",
                    "Este canal está desligado nas configurações de lembrete.");
        }
    }

    private List<CollectionMessageResult> individualMessages(
            BuildCollectionMessagesCommand command, NotificationSettings settings, List<MemberReminder> reminders) {
        Map<UUID, String> names = memberDirectory.findAllOf(command.groupId()).stream()
                .collect(Collectors.toMap(MemberName::memberId, MemberName::fullName, (first, second) -> first));
        Collator collator = Collator.getInstance(Locale.of("pt", "BR"));
        return reminders.stream()
                .map(reminder -> {
                    String name = names.getOrDefault(reminder.memberId(), "(membro não encontrado)");
                    String text = MessageTemplates.render(settings.effectiveIndividualTemplate(), Map.of(
                            "nome", name,
                            "valor", PtBrFormat.currency(reminder.outstanding()),
                            "vencimento", PtBrFormat.date(reminder.earliestDue()),
                            "quantidade", String.valueOf(reminder.charges())));
                    return new CollectionMessageResult(reminder.memberId(), name, reminder.outstanding(), text);
                })
                .sorted(Comparator.comparing(CollectionMessageResult::memberName, collator))
                .toList();
    }
}
