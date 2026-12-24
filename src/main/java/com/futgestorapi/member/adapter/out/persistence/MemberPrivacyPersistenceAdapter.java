package com.futgestorapi.member.adapter.out.persistence;

import com.futgestorapi.member.adapter.out.persistence.entity.MemberCollectionConsentJpaEntity;
import com.futgestorapi.member.adapter.out.persistence.entity.MemberPrivacyAuditJpaEntity;
import com.futgestorapi.member.adapter.out.persistence.repository.MemberCollectionConsentJpaRepository;
import com.futgestorapi.member.adapter.out.persistence.repository.MemberPrivacyAuditJpaRepository;
import com.futgestorapi.member.application.port.out.DeleteCollectionConsentPort;
import com.futgestorapi.member.application.port.out.ListPrivacyAuditPort;
import com.futgestorapi.member.application.port.out.LoadCollectionConsentPort;
import com.futgestorapi.member.application.port.out.SavePrivacyAuditPort;
import com.futgestorapi.member.domain.model.CollectionConsent;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.member.domain.model.PrivacyAuditAction;
import com.futgestorapi.member.domain.model.PrivacyAuditEntry;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
class MemberPrivacyPersistenceAdapter
        implements SavePrivacyAuditPort, ListPrivacyAuditPort, LoadCollectionConsentPort, DeleteCollectionConsentPort {

    private final MemberPrivacyAuditJpaRepository auditRepository;
    private final MemberCollectionConsentJpaRepository consentRepository;

    MemberPrivacyPersistenceAdapter(
            MemberPrivacyAuditJpaRepository auditRepository, MemberCollectionConsentJpaRepository consentRepository) {
        this.auditRepository = auditRepository;
        this.consentRepository = consentRepository;
    }

    @Override
    public PrivacyAuditEntry save(PrivacyAuditEntry entry) {
        return toDomain(auditRepository.save(new MemberPrivacyAuditJpaEntity(
                entry.id(), entry.groupId().value(), entry.memberId().value(), entry.action().name(),
                entry.performedBy(), entry.performedAt())));
    }

    @Override
    public List<PrivacyAuditEntry> findLatestByGroup(GroupId groupId) {
        return auditRepository.findTop200ByGroupIdOrderByPerformedAtDesc(groupId.value()).stream()
                .map(MemberPrivacyPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public Optional<CollectionConsent> findByMember(MemberId memberId) {
        return consentRepository.findById(memberId.value()).map(MemberPrivacyPersistenceAdapter::toDomain);
    }

    @Override
    public void deleteByMember(MemberId memberId) {
        consentRepository.findById(memberId.value()).ifPresent(consentRepository::delete);
    }

    private static PrivacyAuditEntry toDomain(MemberPrivacyAuditJpaEntity entity) {
        return new PrivacyAuditEntry(
                entity.getId(), new GroupId(entity.getGroupId()), new MemberId(entity.getMemberId()),
                PrivacyAuditAction.valueOf(entity.getAction()), entity.getPerformedBy(), entity.getPerformedAt());
    }

    private static CollectionConsent toDomain(MemberCollectionConsentJpaEntity entity) {
        return new CollectionConsent(
                new MemberId(entity.getMemberId()), new GroupId(entity.getGroupId()), entity.isWhatsapp(),
                entity.getUpdatedAt());
    }
}
