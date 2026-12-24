package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.SetCollectionConsentCommand;
import com.futgestorapi.member.application.port.in.SetCollectionConsentUseCase;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveCollectionConsentPort;
import com.futgestorapi.member.application.result.CollectionConsentResult;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.exception.PhoneRequiredForConsentException;
import com.futgestorapi.member.domain.model.CollectionConsent;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/**
 * O gestor registra se o membro autorizou ser cobrado pelo WhatsApp. O padrão é não autorizado (LGPD).
 * O telefone nunca vai para o log.
 */
@Service
@Transactional
public class SetCollectionConsentService implements SetCollectionConsentUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(SetCollectionConsentService.class);

    private final ManagerAccess managerAccess;
    private final LoadMemberPort loadMemberPort;
    private final SaveCollectionConsentPort saveConsentPort;
    private final Clock clock;

    public SetCollectionConsentService(
            ManagerAccess managerAccess, LoadMemberPort loadMemberPort, SaveCollectionConsentPort saveConsentPort,
            Clock clock) {
        this.managerAccess = managerAccess;
        this.loadMemberPort = loadMemberPort;
        this.saveConsentPort = saveConsentPort;
        this.clock = clock;
    }

    @Override
    public CollectionConsentResult execute(SetCollectionConsentCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());

        Member member = loadMemberPort.findByIdAndGroup(command.memberId(), command.groupId())
                .orElseThrow(MemberNotFoundException::new);
        if (command.whatsapp() && member.phone() == null) {
            throw new PhoneRequiredForConsentException();
        }

        CollectionConsent saved = saveConsentPort.save(new CollectionConsent(
                member.id(), command.groupId(), command.whatsapp(), Instant.now(clock)));
        LOG.info("Autorização de cobrança alterada: grupo={} membro={} whatsapp={}",
                command.groupId().value(), member.id().value(), saved.whatsapp());
        return new CollectionConsentResult(member.id().value(), saved.whatsapp());
    }
}
