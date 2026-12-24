package com.futgestorapi.group.application.port.out;

import com.futgestorapi.group.domain.model.FootballGroup;

public interface SaveGroupPort {

    boolean slugExists(String slug);

    FootballGroup save(FootballGroup group);
}
