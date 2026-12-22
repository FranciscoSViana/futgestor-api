package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GetDelinquencyReportCommand;
import com.futgestorapi.billing.application.port.in.GetDelinquencyReportUseCase;
import com.futgestorapi.billing.application.port.out.ListOverdueChargesPort;
import com.futgestorapi.billing.application.result.DelinquencyReportResult;
import com.futgestorapi.billing.application.result.DelinquentMemberResult;
import com.futgestorapi.billing.domain.model.DelinquencyCalculator;
import com.futgestorapi.billing.domain.model.MemberDebt;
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
 * Inadimplência do grupo numa data: quem deve, quanto e há quantos dias. Só para gestor.
 */
@Service
@Transactional(readOnly = true)
public class GetDelinquencyReportService implements GetDelinquencyReportUseCase {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private final ManagerAccess managerAccess;
    private final ListOverdueChargesPort listOverdueChargesPort;
    private final MemberDirectoryLookup memberDirectory;

    public GetDelinquencyReportService(
            ManagerAccess managerAccess, ListOverdueChargesPort listOverdueChargesPort,
            MemberDirectoryLookup memberDirectory) {
        this.managerAccess = managerAccess;
        this.listOverdueChargesPort = listOverdueChargesPort;
        this.memberDirectory = memberDirectory;
    }

    @Override
    public DelinquencyReportResult execute(GetDelinquencyReportCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        LocalDate asOf = command.asOf() != null ? command.asOf() : LocalDate.now(ZONE);

        List<MemberDebt> debts = DelinquencyCalculator.calculate(
                listOverdueChargesPort.findDueBefore(command.groupId(), asOf), asOf);
        Map<UUID, String> names = memberDirectory.findAllOf(command.groupId()).stream()
                .collect(Collectors.toMap(MemberName::memberId, MemberName::fullName, (first, second) -> first));
        Collator collator = Collator.getInstance(Locale.of("pt", "BR"));

        List<DelinquentMemberResult> members = debts.stream()
                .map(debt -> new DelinquentMemberResult(
                        debt.memberId(), names.getOrDefault(debt.memberId(), debt.memberId().toString()),
                        debt.overdueCharges(), debt.outstanding(), debt.oldestDueDate(), debt.daysLate()))
                .sorted(Comparator.comparingLong(DelinquentMemberResult::daysLate).reversed()
                        .thenComparing(DelinquentMemberResult::outstanding, Comparator.reverseOrder())
                        .thenComparing(DelinquentMemberResult::memberName, collator))
                .toList();
        BigDecimal total = members.stream()
                .map(DelinquentMemberResult::outstanding)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        return new DelinquencyReportResult(asOf, total, members);
    }
}
