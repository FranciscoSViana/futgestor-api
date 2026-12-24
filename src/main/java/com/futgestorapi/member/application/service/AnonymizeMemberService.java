package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.AnonymizeMemberCommand;
import com.futgestorapi.member.application.port.in.AnonymizeMemberUseCase;
import com.futgestorapi.member.application.port.out.DeleteCollectionConsentPort;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.application.port.out.SavePrivacyAuditPort;
import com.futgestorapi.member.application.result.AnonymizeMemberResult;
import com.futgestorapi.member.domain.exception.AnonymizeConfirmationMismatchException;
import com.futgestorapi.member.domain.exception.MemberAlreadyAnonymizedException;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.PrivacyAuditAction;
import com.futgestorapi.member.domain.model.PrivacyAuditEntry;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberIdentityData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;

/**
 * Anonimização de um membro (LGPD). Tudo acontece numa transação só: ou apaga o que identifica a pessoa em todos os
 * lugares, ou não muda nada. Os lançamentos do ledger não são tocados (são imutáveis e só guardam valores e datas
 * ligados ao id do membro, que depois disso não identifica mais ninguém).
 */
@Service
@Transactional
public class AnonymizeMemberService implements AnonymizeMemberUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(AnonymizeMemberService.class);

    private final ManagerAccess managerAccess;
    private final LoadMemberPort loadMemberPort;
    private final SaveMemberPort saveMemberPort;
    private final DeleteCollectionConsentPort deleteConsentPort;
    private final MemberIdentityData identityData;
    private final SavePrivacyAuditPort saveAuditPort;
    private final Clock clock;

    public AnonymizeMemberService(
            ManagerAccess managerAccess, LoadMemberPort loadMemberPort, SaveMemberPort saveMemberPort,
            DeleteCollectionConsentPort deleteConsentPort, MemberIdentityData identityData,
            SavePrivacyAuditPort saveAuditPort, Clock clock) {
        this.managerAccess = managerAccess;
        this.loadMemberPort = loadMemberPort;
        this.saveMemberPort = saveMemberPort;
        this.deleteConsentPort = deleteConsentPort;
        this.identityData = identityData;
        this.saveAuditPort = saveAuditPort;
        this.clock = clock;
    }

    @Override
    public AnonymizeMemberResult execute(AnonymizeMemberCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());

        Member member = loadMemberPort.findByIdAndGroup(command.memberId(), command.groupId())
                .orElseThrow(MemberNotFoundException::new);
        if (member.isAnonymized()) {
            throw new MemberAlreadyAnonymizedException();
        }
        if (!normalize(member.fullName()).equals(normalize(command.confirmName()))) {
            throw new AnonymizeConfirmationMismatchException();
        }

        identityData.anonymizeInvitations(command.groupId(), member.id().value());
        deleteConsentPort.deleteByMember(member.id());
        saveMemberPort.save(member.anonymize());

        Instant now = Instant.now(clock);
        saveAuditPort.save(PrivacyAuditEntry.of(
                command.groupId(), member.id(), PrivacyAuditAction.ANONYMIZE, command.requestedBy(), now));
        LOG.info("Membro anonimizado: grupo={} membro={}", command.groupId().value(), member.id().value());
        return new AnonymizeMemberResult(member.id().value(), now);
    }

    /** Ignora maiúsculas e espaços repetidos, para o gestor não errar por detalhe de digitação. */
    private static String normalize(String text) {
        return text == null ? "" : text.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
