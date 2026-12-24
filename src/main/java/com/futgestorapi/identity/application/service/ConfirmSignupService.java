package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.ConfirmSignupCommand;
import com.futgestorapi.identity.application.port.in.ConfirmSignupUseCase;
import com.futgestorapi.identity.application.port.out.LoadPendingSignupPort;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.application.port.out.SaveMembershipPort;
import com.futgestorapi.identity.application.port.out.SavePendingSignupPort;
import com.futgestorapi.identity.application.port.out.SaveUserPort;
import com.futgestorapi.identity.application.port.out.SignupMailPort;
import com.futgestorapi.identity.application.port.out.TokenGeneratorPort;
import com.futgestorapi.identity.application.result.ConfirmSignupResult;
import com.futgestorapi.identity.domain.exception.EmailAlreadyRegisteredException;
import com.futgestorapi.identity.domain.exception.SignupLinkInvalidException;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.PendingSignup;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.tenant.GroupProvisioner;
import com.futgestorapi.shared.tenant.GroupSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@Transactional
public class ConfirmSignupService implements ConfirmSignupUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(ConfirmSignupService.class);

    private final LoadPendingSignupPort loadPendingSignupPort;
    private final SavePendingSignupPort savePendingSignupPort;
    private final LoadUserPort loadUserPort;
    private final SaveUserPort saveUserPort;
    private final SaveMembershipPort saveMembershipPort;
    private final TokenGeneratorPort tokenGeneratorPort;
    private final GroupProvisioner groupProvisioner;
    private final SignupMailPort mailPort; // pode ser nulo: o boas-vindas é opcional
    private final Clock clock;
    private final String webBaseUrl;
    private final String loginPath;

    @Autowired
    public ConfirmSignupService(
            LoadPendingSignupPort loadPendingSignupPort,
            SavePendingSignupPort savePendingSignupPort,
            LoadUserPort loadUserPort,
            SaveUserPort saveUserPort,
            SaveMembershipPort saveMembershipPort,
            TokenGeneratorPort tokenGeneratorPort,
            GroupProvisioner groupProvisioner,
            ObjectProvider<SignupMailPort> mailPort,
            Clock clock,
            @Value("${futgestor.recovery.web-base-url:${FUTGESTOR_WEB_BASE_URL:http://localhost:4200}}") String webBaseUrl,
            @Value("${futgestor.signup.login-path:/login}") String loginPath) {
        this(loadPendingSignupPort, savePendingSignupPort, loadUserPort, saveUserPort, saveMembershipPort,
                tokenGeneratorPort, groupProvisioner, mailPort.getIfAvailable(), clock, webBaseUrl, loginPath);
    }

    public ConfirmSignupService(
            LoadPendingSignupPort loadPendingSignupPort,
            SavePendingSignupPort savePendingSignupPort,
            LoadUserPort loadUserPort,
            SaveUserPort saveUserPort,
            SaveMembershipPort saveMembershipPort,
            TokenGeneratorPort tokenGeneratorPort,
            GroupProvisioner groupProvisioner,
            SignupMailPort mailPort,
            Clock clock,
            String webBaseUrl,
            String loginPath) {
        this.loadPendingSignupPort = loadPendingSignupPort;
        this.savePendingSignupPort = savePendingSignupPort;
        this.loadUserPort = loadUserPort;
        this.saveUserPort = saveUserPort;
        this.saveMembershipPort = saveMembershipPort;
        this.tokenGeneratorPort = tokenGeneratorPort;
        this.groupProvisioner = groupProvisioner;
        this.mailPort = mailPort;
        this.clock = clock;
        this.webBaseUrl = webBaseUrl.endsWith("/") ? webBaseUrl.substring(0, webBaseUrl.length() - 1) : webBaseUrl;
        this.loginPath = loginPath;
    }

    @Override
    public ConfirmSignupResult execute(ConfirmSignupCommand command) {
        Instant now = clock.instant();
        PendingSignup signup = loadPendingSignupPort.findByTokenHash(tokenGeneratorPort.hash(command.token().strip()))
                .filter(pending -> pending.usableAt(now))
                .orElseThrow(SignupLinkInvalidException::new);

        if (loadUserPort.findByEmail(signup.email()).isPresent()) {
            throw new EmailAlreadyRegisteredException();
        }

        UserAccount user = saveUserPort.save(
                UserAccount.invite(UserId.newId(), signup.email(), signup.fullName()).activate(signup.passwordHash()));
        GroupSummary group = groupProvisioner.createGroup(signup.groupName());
        saveMembershipPort.save(new GroupMembership(user.id(), group.id(), GroupRole.MANAGER, true));
        savePendingSignupPort.save(signup.confirmedAt(now));

        LOG.info("Cadastro confirmado: grupo criado ({})", group.slug());
        sendWelcome(signup, group);
        return new ConfirmSignupResult(group.slug(), group.name());
    }

    private void sendWelcome(PendingSignup signup, GroupSummary group) {
        if (mailPort == null) {
            return;
        }
        try {
            mailPort.sendWelcome(signup.email(), signup.fullName(), group.name(), webBaseUrl + loginPath);
        } catch (RuntimeException exception) {
            LOG.warn("Falha ao enviar e-mail de boas-vindas ({})", exception.getClass().getSimpleName());
        }
    }
}
