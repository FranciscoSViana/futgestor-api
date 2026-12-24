package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.ListPrivacyAuditCommand;
import com.futgestorapi.member.application.port.in.ListPrivacyAuditUseCase;
import com.futgestorapi.member.application.port.out.ListMembersPort;
import com.futgestorapi.member.application.port.out.ListPrivacyAuditPort;
import com.futgestorapi.member.application.result.PrivacyAuditEntryResult;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ListPrivacyAuditService implements ListPrivacyAuditUseCase {

    private static final String UNKNOWN_MEMBER = "(membro não encontrado)";

    private final ManagerAccess managerAccess;
    private final ListPrivacyAuditPort listAuditPort;
    private final ListMembersPort listMembersPort;

    public ListPrivacyAuditService(
            ManagerAccess managerAccess, ListPrivacyAuditPort listAuditPort, ListMembersPort listMembersPort) {
        this.managerAccess = managerAccess;
        this.listAuditPort = listAuditPort;
        this.listMembersPort = listMembersPort;
    }

    @Override
    public List<PrivacyAuditEntryResult> execute(ListPrivacyAuditCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());

        Map<UUID, String> names = new HashMap<>();
        for (Member member : listMembersPort.findByGroup(command.groupId())) {
            names.put(member.id().value(), member.fullName());
        }
        return listAuditPort.findLatestByGroup(command.groupId()).stream()
                .map(entry -> new PrivacyAuditEntryResult(
                        entry.id(), entry.memberId().value(),
                        names.getOrDefault(entry.memberId().value(), UNKNOWN_MEMBER),
                        entry.action().name(), entry.performedBy(), entry.performedAt()))
                .toList();
    }
}
