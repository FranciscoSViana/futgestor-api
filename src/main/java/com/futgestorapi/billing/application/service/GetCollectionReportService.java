package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GetCollectionReportCommand;
import com.futgestorapi.billing.application.port.in.GetCollectionReportUseCase;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.result.CollectionMonthResult;
import com.futgestorapi.billing.application.result.CollectionReportResult;
import com.futgestorapi.billing.domain.model.CollectionCalculator;
import com.futgestorapi.billing.domain.model.MonthCollection;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Arrecadação mês a mês num período de até 24 meses. Só para gestor.
 */
@Service
@Transactional(readOnly = true)
public class GetCollectionReportService implements GetCollectionReportUseCase {

    public static final int MAX_MONTHS = 24;

    private final ManagerAccess managerAccess;
    private final ListChargesPort listChargesPort;

    public GetCollectionReportService(ManagerAccess managerAccess, ListChargesPort listChargesPort) {
        this.managerAccess = managerAccess;
        this.listChargesPort = listChargesPort;
    }

    @Override
    public CollectionReportResult execute(GetCollectionReportCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        YearMonth from = command.from();
        YearMonth to = command.to();
        if (to.isBefore(from)) {
            throw new BusinessRuleException("REPORT_PERIOD_INVALID", "O mês final não pode ser anterior ao inicial");
        }
        if (ChronoUnit.MONTHS.between(from, to) + 1 > MAX_MONTHS) {
            throw new BusinessRuleException("REPORT_PERIOD_INVALID",
                    "O período do relatório vai até " + MAX_MONTHS + " meses");
        }

        List<CollectionMonthResult> months = new ArrayList<>();
        BigDecimal billed = BigDecimal.ZERO.setScale(2);
        BigDecimal paid = BigDecimal.ZERO.setScale(2);
        BigDecimal outstanding = BigDecimal.ZERO.setScale(2);
        for (YearMonth month = from; !month.isAfter(to); month = month.plusMonths(1)) {
            MonthCollection collection = CollectionCalculator.summarize(
                    month, listChargesPort.findByGroupAndMonth(command.groupId(), month));
            months.add(toResult(collection));
            billed = billed.add(collection.billed());
            paid = paid.add(collection.paid());
            outstanding = outstanding.add(collection.outstanding());
        }
        return new CollectionReportResult(from, to, billed, paid, outstanding, months);
    }

    private static CollectionMonthResult toResult(MonthCollection collection) {
        Map<String, BigDecimal> byKind = new LinkedHashMap<>();
        collection.billedByKind().forEach((kind, amount) -> byKind.put(kind.name(), amount));
        Map<String, Integer> byStatus = new LinkedHashMap<>();
        collection.countByStatus().forEach((status, count) -> byStatus.put(status.name(), count));
        return new CollectionMonthResult(
                collection.month(), collection.billed(), collection.paid(), collection.outstanding(),
                collection.chargeCount(), collection.cancelledCount(), byKind, byStatus);
    }
}
