package com.futgestorapi.group.application.port.in;

import com.futgestorapi.group.domain.model.FootballGroup;

public interface GetGroupBrandingUseCase {

    /**
     * Retorna o grupo ativo com o slug informado ou lança GroupNotFoundException.
     */
    FootballGroup execute(String slug);
}
