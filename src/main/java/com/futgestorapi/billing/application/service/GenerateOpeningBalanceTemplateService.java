package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GenerateOpeningBalanceTemplateCommand;
import com.futgestorapi.billing.application.port.in.GenerateOpeningBalanceTemplateUseCase;
import com.futgestorapi.billing.application.result.OpeningBalanceTemplateResult;
import com.futgestorapi.billing.domain.model.OpeningBalanceCsvTemplate;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Gera o modelo de saldo inicial com todos os membros do grupo, em ordem alfabética.
 */
@Service
@Transactional(readOnly = true)
public class GenerateOpeningBalanceTemplateService implements GenerateOpeningBalanceTemplateUseCase {

    public static final String FILE_NAME = "saldo-inicial-modelo.csv";

    private static final String BYTE_ORDER_MARK = "\uFEFF";

    private final ManagerAccess managerAccess;
    private final MemberDirectoryLookup memberDirectoryLookup;

    public GenerateOpeningBalanceTemplateService(
            ManagerAccess managerAccess, MemberDirectoryLookup memberDirectoryLookup) {
        this.managerAccess = managerAccess;
        this.memberDirectoryLookup = memberDirectoryLookup;
    }

    @Override
    public OpeningBalanceTemplateResult execute(GenerateOpeningBalanceTemplateCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        Collator collator = Collator.getInstance(Locale.of("pt", "BR"));
        List<MemberName> members = memberDirectoryLookup.findAllOf(command.groupId()).stream()
                .sorted(Comparator.comparing(MemberName::fullName, collator))
                .toList();
        String csv = BYTE_ORDER_MARK + OpeningBalanceCsvTemplate.render(members);
        return new OpeningBalanceTemplateResult(FILE_NAME, csv.getBytes(StandardCharsets.UTF_8), members.size());
    }
}
