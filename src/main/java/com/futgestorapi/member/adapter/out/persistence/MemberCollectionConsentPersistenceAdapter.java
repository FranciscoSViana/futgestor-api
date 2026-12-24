package com.futgestorapi.member.adapter.out.persistence;

import com.futgestorapi.member.adapter.out.persistence.entity.MemberCollectionConsentJpaEntity;
import com.futgestorapi.member.adapter.out.persistence.repository.MemberCollectionConsentJpaRepository;
import com.futgestorapi.member.application.port.out.ListCollectionConsentsPort;
import com.futgestorapi.member.application.port.out.SaveCollectionConsentPort;
import com.futgestorapi.member.domain.model.CollectionConsent;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
class MemberCollectionConsentPersistenceAdapter implements SaveCollectionConsentPort, ListCollectionConsentsPort {

    private final MemberCollectionConsentJpaRepository repository;

    MemberCollectionConsentPersistenceAdapter(MemberCollectionConsentJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public CollectionConsent save(CollectionConsent consent) {
        return toDomain(repository.save(new MemberCollectionConsentJpaEntity(
                consent.memberId().value(), consent.groupId().value(), consent.whatsapp(), consent.updatedAt())));
    }

    @Override
    public List<CollectionConsent> findGrantedByGroup(GroupId groupId) {
        return repository.findByGroupIdAndWhatsappTrue(groupId.value()).stream()
                .map(MemberCollectionConsentPersistenceAdapter::toDomain)
                .toList();
    }

    private static CollectionConsent toDomain(MemberCollectionConsentJpaEntity entity) {
        return new CollectionConsent(
                new MemberId(entity.getMemberId()), new GroupId(entity.getGroupId()), entity.isWhatsapp(),
                entity.getUpdatedAt());
    }
}
