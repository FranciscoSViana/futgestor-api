package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GenerateMonthForAllGroupsCommand;
import com.futgestorapi.billing.application.port.in.GenerateMonthForAllGroupsUseCase;
import com.futgestorapi.billing.application.result.GenerateMonthForAllGroupsResult;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ActiveGroupIdsLookup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Propositalmente SEM @Transactional: cada grupo roda na transação própria de {@link MonthChargesIssuingService},
 * então a falha de um grupo não desfaz nem bloqueia os demais. Grupo com o mês fechado é ignorado (não é falha).
 */
@Service
public class GenerateMonthForAllGroupsService implements GenerateMonthForAllGroupsUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(GenerateMonthForAllGroupsService.class);

    private final ActiveGroupIdsLookup activeGroups;
    private final MonthChargesIssuingService issuing;

    public GenerateMonthForAllGroupsService(ActiveGroupIdsLookup activeGroups, MonthChargesIssuingService issuing) {
        this.activeGroups = activeGroups;
        this.issuing = issuing;
    }

    @Override
    public GenerateMonthForAllGroupsResult execute(GenerateMonthForAllGroupsCommand command) {
        List<GroupId> groups = activeGroups.findAllActiveGroupIds();
        int failed = 0;
        int created = 0;
        for (GroupId groupId : groups) {
            try {
                created += issuing.issue(groupId, command.month()).created();
            } catch (RuntimeException exception) {
                if (isMonthClosed(exception)) { // NOVO
                    LOG.info("Mês {} do grupo {} está fechado; geração ignorada", command.month(), groupId.value());
                    continue;
                }
                failed++;
                LOG.error("Falha ao gerar o mês {} do grupo {}", command.month(), groupId.value(), exception);
            }
        }
        return new GenerateMonthForAllGroupsResult(command.month(), groups.size(), failed, created);
    }

    private static boolean isMonthClosed(RuntimeException exception) { // NOVO
        return exception instanceof BusinessRuleException rule
                && MonthClosureGuardService.MONTH_CLOSED.equals(rule.code());
    }
}
