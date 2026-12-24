package com.futgestorapi.identity.adapter.out.persistence;

import com.futgestorapi.identity.adapter.out.persistence.repository.InvitationJpaRepository;
import com.futgestorapi.identity.application.port.out.AnonymizeInvitationsPort;
import com.futgestorapi.identity.application.port.out.ListInvitationsByMemberPort;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberIdentitySnapshot;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
class InvitationPrivacyPersistenceAdapter implements ListInvitationsByMemberPort, AnonymizeInvitationsPort {

    private final InvitationJpaRepository repository;

    InvitationPrivacyPersistenceAdapter(InvitationJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<MemberIdentitySnapshot.InvitationData> findByMember(GroupId groupId, UUID memberId) {
        return repository.findByGroupIdAndMemberIdOrderByCreatedAtAsc(groupId.value(), memberId).stream()
                .map(invitation -> new MemberIdentitySnapshot.InvitationData(
                        invitation.getEmail(), invitation.getStatus().name(), invitation.getCreatedAt(),
                        invitation.getAcceptedAt()))
                .toList();
    }

    @Override
    public int anonymizeByMember(GroupId groupId, UUID memberId) {
        return repository.anonymizeByMember(groupId.value(), memberId);
    }
}
