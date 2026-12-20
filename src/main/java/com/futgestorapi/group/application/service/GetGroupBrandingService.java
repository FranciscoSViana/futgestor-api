package com.futgestorapi.group.application.service;

import com.futgestorapi.group.application.port.in.GetGroupBrandingUseCase;
import com.futgestorapi.group.application.port.out.LoadGroupPort;
import com.futgestorapi.group.domain.exception.GroupNotFoundException;
import com.futgestorapi.group.domain.model.FootballGroup;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class GetGroupBrandingService implements GetGroupBrandingUseCase {

    private final LoadGroupPort loadGroupPort;

    public GetGroupBrandingService(LoadGroupPort loadGroupPort) {
        this.loadGroupPort = loadGroupPort;
    }

    @Override
    public FootballGroup execute(String slug) {
        String normalized = slug == null ? "" : slug.strip().toLowerCase(Locale.ROOT);
        return loadGroupPort.findActiveBySlug(normalized).orElseThrow(GroupNotFoundException::new);
    }
}
