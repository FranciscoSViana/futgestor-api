package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.ExportMemberDataCommand;
import com.futgestorapi.member.application.port.in.ExportMemberDataUseCase;
import com.futgestorapi.member.application.port.out.LoadCollectionConsentPort;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SavePrivacyAuditPort;
import com.futgestorapi.member.application.result.MemberPersonalDataResult;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.CollectionConsent;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.PrivacyAuditAction;
import com.futgestorapi.member.domain.model.PrivacyAuditEntry;
import com.futgestorapi.shared.domain.model.MemberIdentitySnapshot;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberIdentityData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Exportação dos dados pessoais de um membro (LGPD). Só o gestor; cada exportação entra na trilha de privacidade.
 * Nome, telefone e e-mail nunca vão para o log.
 */
@Service
@Transactional
public class ExportMemberDataService implements ExportMemberDataUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(ExportMemberDataService.class);

    private final ManagerAccess managerAccess;
    private final LoadMemberPort loadMemberPort;
    private final LoadCollectionConsentPort loadConsentPort;
    private final MemberIdentityData identityData;
    private final SavePrivacyAuditPort saveAuditPort;
    private final Clock clock;

    public ExportMemberDataService(
            ManagerAccess managerAccess, LoadMemberPort loadMemberPort, LoadCollectionConsentPort loadConsentPort,
            MemberIdentityData identityData, SavePrivacyAuditPort saveAuditPort, Clock clock) {
        this.managerAccess = managerAccess;
        this.loadMemberPort = loadMemberPort;
        this.loadConsentPort = loadConsentPort;
        this.identityData = identityData;
        this.saveAuditPort = saveAuditPort;
        this.clock = clock;
    }

    @Override
    public MemberPersonalDataResult execute(ExportMemberDataCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());

        Member member = loadMemberPort.findByIdAndGroup(command.memberId(), command.groupId())
                .orElseThrow(MemberNotFoundException::new);
        Optional<CollectionConsent> consent = loadConsentPort.findByMember(member.id());
        MemberIdentitySnapshot identity = identityData.snapshotOf(
                command.groupId(), member.id().value(), member.linkedUserId());

        Instant now = Instant.now(clock);
        saveAuditPort.save(PrivacyAuditEntry.of(
                command.groupId(), member.id(), PrivacyAuditAction.EXPORT, command.requestedBy(), now));
        LOG.info("Dados pessoais exportados: grupo={} membro={}", command.groupId().value(), member.id().value());

        List<MemberPersonalDataResult.InvitationDataResult> invitations = identity.invitations().stream()
                .map(invitation -> new MemberPersonalDataResult.InvitationDataResult(
                        invitation.email(), invitation.status(), invitation.createdAt(), invitation.acceptedAt()))
                .toList();
        return new MemberPersonalDataResult(
                member.id().value(),
                member.fullName(),
                member.phone() == null ? null : member.phone().digits(),
                member.position().name(),
                member.joinedOn(),
                member.notes(),
                member.status().name(),
                member.isAnonymized(),
                consent.map(CollectionConsent::whatsapp).orElse(false),
                consent.map(CollectionConsent::updatedAt).orElse(null),
                identity.accountEmail(),
                invitations,
                now);
    }
}
