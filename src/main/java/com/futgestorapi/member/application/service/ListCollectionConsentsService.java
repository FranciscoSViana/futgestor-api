package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.ListCollectionConsentsCommand;
import com.futgestorapi.member.application.port.in.ListCollectionConsentsUseCase;
import com.futgestorapi.member.application.port.out.ListCollectionConsentsPort;
import com.futgestorapi.member.application.result.CollectionConsentResult;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ListCollectionConsentsService implements ListCollectionConsentsUseCase {

    private final ManagerAccess managerAccess;
    private final ListCollectionConsentsPort listConsentsPort;

    public ListCollectionConsentsService(ManagerAccess managerAccess, ListCollectionConsentsPort listConsentsPort) {
        this.managerAccess = managerAccess;
        this.listConsentsPort = listConsentsPort;
    }

    @Override
    public List<CollectionConsentResult> execute(ListCollectionConsentsCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        return listConsentsPort.findGrantedByGroup(command.groupId()).stream()
                .map(consent -> new CollectionConsentResult(consent.memberId().value(), consent.whatsapp()))
                .toList();
    }
}
