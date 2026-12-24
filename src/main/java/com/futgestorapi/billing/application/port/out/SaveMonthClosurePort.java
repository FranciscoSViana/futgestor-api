package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.MonthClosure;
import com.futgestorapi.billing.domain.model.MonthClosureEvent;

public interface SaveMonthClosurePort {

    /**
     * Grava o estado e o evento juntos (na transação de quem chama).
     */
    void save(MonthClosure closure, MonthClosureEvent event);
}
