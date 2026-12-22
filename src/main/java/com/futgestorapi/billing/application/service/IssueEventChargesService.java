package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.EventChargeShareCommand;
import com.futgestorapi.billing.application.command.IssueEventChargesCommand;
import com.futgestorapi.billing.application.port.in.IssueEventChargesUseCase;
import com.futgestorapi.billing.application.port.out.*;
import com.futgestorapi.billing.application.result.IssueEventChargesResult;
import com.futgestorapi.billing.domain.exception.EventChargesAlreadyIssuedException;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Gera uma cobrança por membro com a parte dele no evento, no mês da data do evento, e abate o crédito que o
 * membro já tem. Recusa mês fechado (MONTH_CLOSED) e evento já cobrado (EVENT_ALREADY_BILLED); cobranças
 * canceladas não contam, então dá para gerar de novo depois de cancelar.
 */
@Service
@Transactional
public class IssueEventChargesService implements IssueEventChargesUseCase {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String SYSTEM = "sistema";

    private final ManagerAccess managerAccess;
    private final MonthClosureGuardService monthGuard;
    private final LoadBillingSettingsPort loadBillingSettingsPort;
    private final ListEventChargesPort listEventChargesPort;
    private final SaveChargePort saveChargePort;
    private final ListLedgerEntriesPort listLedgerEntriesPort;
    private final SaveLedgerEntryPort saveLedgerEntryPort;
    private final MemberDirectoryLookup memberDirectory;

    public IssueEventChargesService(
            ManagerAccess managerAccess, MonthClosureGuardService monthGuard,
            LoadBillingSettingsPort loadBillingSettingsPort, ListEventChargesPort listEventChargesPort,
            SaveChargePort saveChargePort, ListLedgerEntriesPort listLedgerEntriesPort,
            SaveLedgerEntryPort saveLedgerEntryPort, MemberDirectoryLookup memberDirectory) {
        this.managerAccess = managerAccess;
        this.monthGuard = monthGuard;
        this.loadBillingSettingsPort = loadBillingSettingsPort;
        this.listEventChargesPort = listEventChargesPort;
        this.saveChargePort = saveChargePort;
        this.listLedgerEntriesPort = listLedgerEntriesPort;
        this.saveLedgerEntryPort = saveLedgerEntryPort;
        this.memberDirectory = memberDirectory;
    }

    @Override
    public IssueEventChargesResult execute(IssueEventChargesCommand command) {
        GroupId groupId = command.groupId();
        managerAccess.requireManager(command.requestedBy(), groupId);
        if (command.shares().isEmpty()) {
            throw new BusinessRuleException("EVENT_NO_SHARES", "Não há valores a cobrar neste evento");
        }
        YearMonth month = YearMonth.from(command.eventDate());
        monthGuard.requireOpen(groupId, month);

        boolean alreadyBilled = listEventChargesPort.findByGroupAndEvent(groupId, command.eventId()).stream()
                .anyMatch(charge -> !charge.cancelled());
        if (alreadyBilled) {
            throw new EventChargesAlreadyIssuedException();
        }
        requireDistinctMembersOfTheGroup(command);

        int dueDay = loadBillingSettingsPort.findByGroup(groupId)
                .orElseGet(() -> BillingSettings.defaults(groupId))
                .dueDay();
        LocalDate dueDate = DueDateRule.dueDate(month.plusMonths(1), dueDay);

        List<Charge> issued = command.shares().stream()
                .map(share -> Charge.forEvent(groupId, share.memberId(), month, dueDate, command.eventId(),
                        command.description(), share.amount()))
                .toList();

        List<LedgerEntry> creditEntries = new ArrayList<>();
        List<Charge> finalCharges = applyMemberCredit(groupId, issued, creditEntries);
        saveChargePort.saveAll(finalCharges);
        if (!creditEntries.isEmpty()) {
            saveLedgerEntryPort.saveAll(creditEntries);
        }

        BigDecimal total = finalCharges.stream().map(Charge::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new IssueEventChargesResult(finalCharges.size(), total);
    }

    private void requireDistinctMembersOfTheGroup(IssueEventChargesCommand command) {
        Set<UUID> known = memberDirectory.findAllOf(command.groupId()).stream()
                .map(MemberName::memberId)
                .collect(Collectors.toSet());
        Set<UUID> seen = new HashSet<>();
        for (EventChargeShareCommand share : command.shares()) {
            if (!known.contains(share.memberId())) {
                throw new BusinessRuleException("EVENT_MEMBER_NOT_FOUND", "Há membro que não pertence ao grupo");
            }
            if (!seen.add(share.memberId())) {
                throw new BusinessRuleException("EVENT_SHARE_DUPLICATED", "Há membro repetido no rateio");
            }
        }
    }

    private List<Charge> applyMemberCredit(GroupId groupId, List<Charge> charges, List<LedgerEntry> entries) {
        LocalDate today = LocalDate.now(ZONE);
        Instant now = Instant.now();
        List<Charge> result = new ArrayList<>();
        for (Charge charge : charges) {
            BigDecimal credit = MemberCredit.balance(
                    listLedgerEntriesPort.findByGroupAndMember(groupId, charge.memberId()));
            if (credit.signum() <= 0) {
                result.add(charge);
                continue;
            }
            BigDecimal applied = credit.min(charge.outstanding());
            result.add(charge.applyPayment(applied));
            entries.add(LedgerEntry.creditApplication(LedgerEntryId.newId(), groupId, charge.memberId(),
                    charge.id().value(), applied, today, SYSTEM, now));
        }
        return result;
    }
}
