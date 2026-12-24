package com.futgestorapi.group.application.service;

import com.futgestorapi.group.application.port.out.SaveGroupPort;
import com.futgestorapi.group.domain.model.FootballGroup;
import com.futgestorapi.group.domain.model.GroupBranding;
import com.futgestorapi.group.domain.model.GroupSlug;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.GroupProvisioner;
import com.futgestorapi.shared.tenant.GroupSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Cria o grupo de quem acabou de se cadastrar. Roda dentro da transação do cadastro: se algo falhar depois,
 * o grupo também é desfeito. As configurações do grupo (mensalidade, lembretes) nascem com os padrões do código.
 */
@Service
@Transactional
public class ProvisionGroupService implements GroupProvisioner {

    static final String PRIMARY = "#0B6E4F";
    static final String SECONDARY = "#F2A900";
    static final String ACCENT = "#B8BEC6";
    private static final int MAX_ATTEMPTS = 200;

    private final SaveGroupPort saveGroupPort;

    public ProvisionGroupService(SaveGroupPort saveGroupPort) {
        this.saveGroupPort = saveGroupPort;
    }

    @Override
    public GroupSummary createGroup(String name) {
        String cleanName = name == null ? "" : name.strip();
        if (cleanName.isEmpty()) {
            throw new IllegalArgumentException("Group name must not be blank");
        }
        String slug = freeSlug(GroupSlug.from(cleanName));
        FootballGroup saved = saveGroupPort.save(new FootballGroup(
                new GroupId(UUID.randomUUID()), slug, cleanName, true, null,
                new GroupBranding(null, PRIMARY, SECONDARY, ACCENT)));
        return new GroupSummary(saved.id(), saved.slug(), saved.name());
    }

    private String freeSlug(String base) {
        String candidate = base;
        for (int attempt = 2; saveGroupPort.slugExists(candidate); attempt++) {
            if (attempt > MAX_ATTEMPTS) {
                return base + "-" + UUID.randomUUID().toString().substring(0, 8);
            }
            candidate = base + "-" + attempt;
        }
        return candidate;
    }
}
