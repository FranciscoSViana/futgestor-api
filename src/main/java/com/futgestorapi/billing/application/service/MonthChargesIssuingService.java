package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.port.out.SaveLedgerEntryPort;
import com.futgestorapi.billing.application.result.GenerateMonthChargesResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.billing.domain.model.LedgerEntryId;
import com.futgestorapi.billing.domain.model.MemberCredit;
import com.futgestorapi.shared.domain.model.GroupId;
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
 * Emite as cobranças que ainda faltam no mês de um grupo (idempotente) e abate, nas cobranças novas, o crédito
 * que o membro já tem. Recusa meses fechados (MONTH_CLOSED). Não verifica permissão: quem chama é responsável
 * por isso (o gestor via caso de uso, ou o gatilho interno autenticado por segredo). Cada chamada roda na sua
 * própria transação quando chamada de fora de uma. Cobranças de evento não contam como mensalidade emitida.
 */
@Service
@Transactional
public class MonthChargesIssuingService {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String SYSTEM = "sistema";

    private final MonthChargesPlanningService planning;
    private final ListChargesPort listChargesPort;
    private final SaveChargePort saveChargePort;
    private final ListLedgerEntriesPort listLedgerEntriesPort;
    private final SaveLedgerEntryPort saveLedgerEntryPort;
    private final MonthClosureGuardService monthGuard;

    public MonthChargesIssuingService(
            MonthChargesPlanningService planning, ListChargesPort listChargesPort, SaveChargePort saveChargePort,
            ListLedgerEntriesPort listLedgerEntriesPort, SaveLedgerEntryPort saveLedgerEntryPort,
            MonthClosureGuardService monthGuard) {
        this.planning = planning;
        this.listChargesPort = listChargesPort;
        this.saveChargePort = saveChargePort;
        this.listLedgerEntriesPort = listLedgerEntriesPort;
        this.saveLedgerEntryPort = saveLedgerEntryPort;
        this.monthGuard = monthGuard;
    }

    public GenerateMonthChargesResult issue(GroupId groupId, YearMonth month) {
        monthGuard.requireOpen(groupId, month);
        List<Charge> generated = planning.planMonth(groupId, month);
        Set<UUID> alreadyIssued = listChargesPort.findByGroupAndMonth(groupId, month).stream()
                .filter(charge -> charge.adjustsChargeId() == null && charge.eventId() == null) // NOVO
                .map(Charge::memberId)
                .collect(Collectors.toSet());
        List<Charge> toSave = generated.stream()
                .filter(charge -> !alreadyIssued.contains(charge.memberId()))
                .toList();

        if (!toSave.isEmpty()) {
            List<LedgerEntry> creditEntries = new ArrayList<>();
            List<Charge> finalCharges = applyMemberCredit(groupId, toSave, creditEntries);
            saveChargePort.saveAll(finalCharges);
            if (!creditEntries.isEmpty()) {
                saveLedgerEntryPort.saveAll(creditEntries);
            }
        }

        BigDecimal totalCreated = toSave.stream().map(Charge::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new GenerateMonthChargesResult(month, toSave.size(), generated.size() - toSave.size(), totalCreated);
    }

    /**
     * Abate o crédito de cada membro nas cobranças novas dele, da mais antiga para a mais nova.
     * Devolve as cobranças já com o valor pago e preenche {@code entries} com os lançamentos correspondentes.
     */
    private List<Charge> applyMemberCredit(GroupId groupId, List<Charge> newCharges, List<LedgerEntry> entries) {
        LocalDate today = LocalDate.now(ZONE);
        Instant now = Instant.now();
        Map<UUID, Charge> replaced = new HashMap<>();

        Map<UUID, List<Charge>> byMember = newCharges.stream().collect(Collectors.groupingBy(Charge::memberId));
        byMember.forEach((memberId, charges) -> {
            BigDecimal credit = MemberCredit.balance(listLedgerEntriesPort.findByGroupAndMember(groupId, memberId));
            for (Charge charge : charges.stream().sorted(Comparator.comparing(Charge::dueDate)).toList()) {
                if (credit.signum() <= 0) {
                    break;
                }
                BigDecimal outstanding = charge.outstanding();
                if (outstanding.signum() <= 0) {
                    continue;
                }
                BigDecimal applied = credit.min(outstanding);
                replaced.put(charge.id().value(), charge.applyPayment(applied));
                entries.add(LedgerEntry.creditApplication(LedgerEntryId.newId(), groupId, memberId,
                        charge.id().value(), applied, today, SYSTEM, now));
                credit = credit.subtract(applied);
            }
        });

        return newCharges.stream().map(charge -> replaced.getOrDefault(charge.id().value(), charge)).toList();
    }
}
