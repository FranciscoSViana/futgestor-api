package com.futgestorapi.group.domain.exception;

import com.futgestorapi.shared.domain.exception.NotFoundException;

public class GroupNotFoundException extends NotFoundException {

    public GroupNotFoundException() {
        super("GROUP_NOT_FOUND", "Grupo não encontrado.");
    }
}
