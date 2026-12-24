package com.futgestorapi.member.application.port.out;

import com.futgestorapi.member.domain.model.PrivacyAuditEntry;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;

public interface ListPrivacyAuditPort {

    /**
     * Os 200 registros mais recentes do grupo, do mais novo para o mais antigo.
     */
    List<PrivacyAuditEntry> findLatestByGroup(GroupId groupId);
}
