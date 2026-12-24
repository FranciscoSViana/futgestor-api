package com.futgestorapi.group.application.port.out;

import com.futgestorapi.group.domain.model.FootballGroup;

import java.util.Optional;

public interface LoadGroupPort {

    Optional<FootballGroup> findActiveBySlug(String slug);
}
