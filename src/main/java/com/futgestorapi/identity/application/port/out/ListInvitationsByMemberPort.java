package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberIdentitySnapshot;

import java.util.List;
import java.util.UUID;

public interface ListInvitationsByMemberPort {

    /**
     * Convites feitos para este cadastro, do mais antigo ao mais novo.
     */
    List<MemberIdentitySnapshot.InvitationData> findByMember(GroupId groupId, UUID memberId);
}
