package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GetAuditTrailCommand;
import com.futgestorapi.billing.application.port.in.GetAuditTrailUseCase;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesByPeriodPort;
import com.futgestorapi.billing.application.port.out.ListMonthClosureEventsPort;
import com.futgestorapi.billing.application.result.AuditEntryResult;
import com.futgestorapi.billing.application.result.AuditTrailResult;
import com.futgestorapi.billing.domain.model.AuditAction;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Trilha de auditoria do billing: junta os lançamentos do ledger e os fechamentos/reaberturas de mês, que já
 * guardam quem fez e quando. Só leitura e só para gestor.
 */
@Service
@Transactional(readOnly = true)
public class GetAuditTrailService implements GetAuditTrailUseCase {

    public static final int MAX_DAYS = 366;
    public static final int MAX_ENTRIES = 500;
    private static final int DEFAULT_DAYS = 30;
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String UNKNOWN_MEMBER = "(membro não encontrado)";

    private final ManagerAccess managerAccess;
    private final ListLedgerEntriesByPeriodPort ledgerPort;
    private final ListMonthClosureEventsPort closurePort;
    private final MemberDirectoryLookup memberDirectory;

    public GetAuditTrailService(
            ManagerAccess managerAccess, ListLedgerEntriesByPeriodPort ledgerPort,
            ListMonthClosureEventsPort closurePort, MemberDirectoryLookup memberDirectory) {
        this.managerAccess = managerAccess;
        this.ledgerPort = ledgerPort;
        this.closurePort = closurePort;
        this.memberDirectory = memberDirectory;
    }

    @Override
    public AuditTrailResult execute(GetAuditTrailCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        LocalDate to = command.to() != null ? command.to() : LocalDate.now(ZONE);
        LocalDate from = command.from() != null ? command.from() : to.minusDays(DEFAULT_DAYS - 1L);
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) + 1 > MAX_DAYS) {
            throw new BusinessRuleException("AUDIT_PERIOD_INVALID",
                    "O período deve ser válido e ter no máximo " + MAX_DAYS + " dias.");
        }
        AuditAction filter = command.action() == null || command.action().isBlank()
                ? null
                : AuditAction.parse(command.action());

        Instant start = from.atStartOfDay(ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(ZONE).toInstant();
        Map<UUID, String> names = memberDirectory.findAllOf(command.groupId()).stream()
                .collect(Collectors.toMap(MemberName::memberId, MemberName::fullName, (first, second) -> first));

        List<AuditEntryResult> all = new ArrayList<>();
        ledgerPort.findRecordedBetween(command.groupId(), start, end).forEach(entry -> all.add(
                new AuditEntryResult(
                        entry.id().value(), entry.recordedAt(), entry.recordedBy(),
                        AuditAction.of(entry.kind()).name(), entry.memberId(),
                        names.getOrDefault(entry.memberId(), UNKNOWN_MEMBER), entry.chargeId(), entry.amount(),
                        null, entry.note())));
        closurePort.findEventsByGroup(command.groupId()).stream()
                .filter(event -> !event.performedAt().isBefore(start) && event.performedAt().isBefore(end))
                .forEach(event -> all.add(new AuditEntryResult(
                        event.id(), event.performedAt(), event.performedBy(),
                        AuditAction.of(event.action()).name(), null, null, null, null, event.month(),
                        event.reason())));

        List<AuditEntryResult> filtered = all.stream()
                .filter(entry -> filter == null || entry.action().equals(filter.name()))
                .sorted(Comparator.comparing(AuditEntryResult::at).reversed())
                .toList();
        boolean truncated = filtered.size() > MAX_ENTRIES;
        return new AuditTrailResult(from, to, truncated, truncated ? filtered.subList(0, MAX_ENTRIES) : filtered);
    }
}
