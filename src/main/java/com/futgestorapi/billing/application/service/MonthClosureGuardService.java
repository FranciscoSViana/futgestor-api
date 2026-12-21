package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.port.out.LoadMonthClosurePort;
import com.futgestorapi.billing.domain.model.MonthClosure;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Service;

import java.time.YearMonth;

/**
 * Trava de mês fechado. Roda dentro da transação de quem chama.
 */
@Service
public class MonthClosureGuardService {

    public static final String MONTH_CLOSED = "MONTH_CLOSED";

    private final LoadMonthClosurePort loadMonthClosurePort;

    public MonthClosureGuardService(LoadMonthClosurePort loadMonthClosurePort) {
        this.loadMonthClosurePort = loadMonthClosurePort;
    }

    public boolean isClosed(GroupId groupId, YearMonth month) {
        return loadMonthClosurePort.find(groupId, month).map(MonthClosure::isClosed).orElse(false);
    }

    public void requireOpen(GroupId groupId, YearMonth month) {
        if (isClosed(groupId, month)) {
            throw new BusinessRuleException(MONTH_CLOSED,
                    "O mês " + month + " está fechado. Reabra o mês para alterar as cobranças dele.");
        }
    }
}
