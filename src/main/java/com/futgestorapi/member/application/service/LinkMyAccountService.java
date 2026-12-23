package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.LinkMyAccountCommand;
import com.futgestorapi.member.application.port.in.LinkMyAccountUseCase;
import com.futgestorapi.member.application.port.out.LoadMemberByUserPort;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.exception.AccountAlreadyLinkedException;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.exception.UserAccountNotFoundException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.UserIdLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * O gestor liga a PRÓPRIA conta ao seu cadastro de membro (quem também joga). Outras pessoas entram por convite;
 * por isso não existe "vincular uma conta qualquer": não dá para descobrir e-mails nem ligar a conta de terceiros.
 */
@Service
@Transactional
public class LinkMyAccountService implements LinkMyAccountUseCase {

    private final ManagerAccess managerAccess;
    private final UserIdLookup userIdLookup;
    private final LoadMemberPort loadMemberPort;
    private final LoadMemberByUserPort loadMemberByUserPort;
    private final SaveMemberPort saveMemberPort;

    public LinkMyAccountService(
            ManagerAccess managerAccess, UserIdLookup userIdLookup, LoadMemberPort loadMemberPort,
            LoadMemberByUserPort loadMemberByUserPort, SaveMemberPort saveMemberPort) {
        this.managerAccess = managerAccess;
        this.userIdLookup = userIdLookup;
        this.loadMemberPort = loadMemberPort;
        this.loadMemberByUserPort = loadMemberByUserPort;
        this.saveMemberPort = saveMemberPort;
    }

    @Override
    public MemberResult execute(LinkMyAccountCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());

        UUID userId = userIdLookup.findUserId(command.requestedBy())
                .orElseThrow(UserAccountNotFoundException::new);
        Member target = loadMemberPort.findByIdAndGroup(command.memberId(), command.groupId())
                .orElseThrow(MemberNotFoundException::new);

        Optional<Member> alreadyMine = loadMemberByUserPort.findByGroupAndUser(command.groupId(), userId);
        if (alreadyMine.isPresent()) {
            if (alreadyMine.get().id().equals(target.id())) {
                return MemberResult.from(target); // mesmo vínculo de novo: nada a gravar
            }
            throw new AccountAlreadyLinkedException();
        }
        // Se o cadastro já tem OUTRA conta, linkToUser lança MemberAlreadyLinkedException.
        return MemberResult.from(saveMemberPort.save(target.linkToUser(userId)));
    }
}
