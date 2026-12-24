package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.ConfirmSignupCommand;
import com.futgestorapi.identity.application.command.RequestSignupCommand;
import com.futgestorapi.identity.application.port.out.LoadPendingSignupPort;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.application.port.out.PasswordHasherPort;
import com.futgestorapi.identity.application.port.out.SaveMembershipPort;
import com.futgestorapi.identity.application.port.out.SavePendingSignupPort;
import com.futgestorapi.identity.application.port.out.SaveUserPort;
import com.futgestorapi.identity.application.port.out.SignupMailPort;
import com.futgestorapi.identity.application.port.out.SignupThrottlePort;
import com.futgestorapi.identity.application.port.out.TokenGeneratorPort;
import com.futgestorapi.identity.application.result.ConfirmSignupResult;
import com.futgestorapi.identity.domain.exception.EmailAlreadyRegisteredException;
import com.futgestorapi.identity.domain.exception.SignupLinkInvalidException;
import com.futgestorapi.identity.domain.exception.SignupRateLimitedException;
import com.futgestorapi.identity.domain.exception.SignupTermsNotAcceptedException;
import com.futgestorapi.identity.domain.exception.WeakPasswordException;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.PendingSignup;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.GroupProvisioner;
import com.futgestorapi.shared.tenant.GroupSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SignupServicesTest {

    private static final Instant NOW = Instant.parse("2026-12-24T10:00:00Z");
    private static final String WEB = "https://app.futgestor.test";

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final Map<String, PendingSignup> pendingByTokenHash = new HashMap<>();
    private final Map<String, UserAccount> usersByEmail = new HashMap<>();
    private final List<GroupMembership> memberships = new ArrayList<>();
    private final List<String> mails = new ArrayList<>();
    private final List<String> links = new ArrayList<>();
    private boolean ipAllowed = true;
    private boolean emailAllowed = true;
    private boolean mailFails = false;
    private int tokenCounter = 0;

    private final TokenGeneratorPort tokens = new TokenGeneratorPort() {
        @Override
        public String newToken() {
            return "token-" + (++tokenCounter);
        }

        @Override
        public String hash(String token) {
            return "h(" + token + ")";
        }
    };
    private final LoadUserPort loadUser = email -> Optional.ofNullable(usersByEmail.get(email.value()));
    private final SaveUserPort saveUser = account -> {
        usersByEmail.put(account.email().value(), account);
        return account;
    };
    private final SaveMembershipPort saveMembership = membership -> {
        memberships.add(membership);
        return membership;
    };
    private final PasswordHasherPort hasher = raw -> "bcrypt(" + raw + ")";
    private final SignupThrottlePort throttle = new SignupThrottlePort() {
        @Override
        public boolean tryAcquireIp(String ipHash) {
            return ipAllowed;
        }

        @Override
        public boolean tryAcquireEmail(Email email) {
            return emailAllowed;
        }
    };
    private final SignupMailPort mail = new SignupMailPort() {
        @Override
        public void sendConfirmation(Email to, String fullName, String link, Instant expiresAt) {
            if (mailFails) {
                throw new IllegalStateException("smtp fora do ar");
            }
            mails.add("CONFIRM:" + to.value());
            links.add(link);
        }

        @Override
        public void sendWelcome(Email to, String fullName, String groupName, String loginLink) {
            mails.add("WELCOME:" + to.value() + ":" + groupName + ":" + loginLink);
        }

        @Override
        public void sendAlreadyRegistered(Email to, String fullName, String loginLink) {
            mails.add("EXISTS:" + to.value());
        }
    };
    private final SavePendingSignupPort savePending = new SavePendingSignupPort() {
        @Override
        public PendingSignup save(PendingSignup signup) {
            pendingByTokenHash.put(signup.tokenHash(), signup);
            return signup;
        }

        @Override
        public void deleteUnconfirmedOf(Email email) {
            pendingByTokenHash.values().removeIf(s -> s.email().equals(email) && s.confirmedAt() == null);
        }
    };
    private final LoadPendingSignupPort loadPending = hash -> Optional.ofNullable(pendingByTokenHash.get(hash));
    private final GroupProvisioner provisioner = name ->
            new GroupSummary(new GroupId(UUID.randomUUID()), name.toLowerCase().replace(' ', '-'), name);

    private RequestSignupService requestService;
    private ConfirmSignupService confirmService;

    @BeforeEach
    void setUp() {
        requestService = new RequestSignupService(loadUser, savePending, hasher, tokens, throttle, mail, clock,
                Duration.ofHours(24), "2026-12", WEB + "/", "/login");
        confirmService = new ConfirmSignupService(loadPending, savePending, loadUser, saveUser, saveMembership, tokens,
                provisioner, mail, clock, WEB, "/login");
    }

    private RequestSignupCommand command(String email) {
        return new RequestSignupCommand("Francisco Viana", new Email(email), "senha-segura-123", "Racha do Bairro", true, "203.0.113.9");
    }

    @Test
    void requestStoresOnlyHashesAndSendsTheConfirmationLink() {
        requestService.execute(command("novo@teste.com"));

        assertThat(pendingByTokenHash).hasSize(1);
        PendingSignup stored = pendingByTokenHash.values().iterator().next();
        assertThat(stored.tokenHash()).isEqualTo("h(token-1)");
        assertThat(stored.passwordHash()).isEqualTo("bcrypt(senha-segura-123)");
        assertThat(stored.ipHash()).isEqualTo("h(ip:203.0.113.9)");
        assertThat(stored.expiresAt()).isEqualTo(NOW.plus(Duration.ofHours(24)));
        assertThat(mails).containsExactly("CONFIRM:novo@teste.com");
        assertThat(links.get(0)).isEqualTo(WEB + "/cadastro/confirmar?token=token-1");
        assertThat(usersByEmail).isEmpty();
    }

    @Test
    void newRequestReplacesThePreviousUnconfirmedOne() {
        requestService.execute(command("novo@teste.com"));
        requestService.execute(command("novo@teste.com"));

        assertThat(pendingByTokenHash).hasSize(1).containsKey("h(token-2)");
    }

    @Test
    void existingAccountGetsTheAlreadyRegisteredMailAndNothingIsStored() {
        usersByEmail.put("dono@teste.com", UserAccount.invite(UserId.newId(), new Email("dono@teste.com"), "Dono").activate("hash"));

        requestService.execute(command("dono@teste.com"));

        assertThat(pendingByTokenHash).isEmpty();
        assertThat(mails).containsExactly("EXISTS:dono@teste.com");
    }

    @Test
    void termsAndPasswordAreValidated() {
        RequestSignupCommand noTerms = new RequestSignupCommand("Ana Souza", new Email("a@teste.com"), "senha-segura-123", "Racha", false, "ip");
        RequestSignupCommand weak = new RequestSignupCommand("Ana Souza", new Email("a@teste.com"), "curta", "Racha", true, "ip");

        assertThatThrownBy(() -> requestService.execute(noTerms)).isInstanceOf(SignupTermsNotAcceptedException.class);
        assertThatThrownBy(() -> requestService.execute(weak)).isInstanceOf(WeakPasswordException.class);
        assertThat(pendingByTokenHash).isEmpty();
    }

    @Test
    void ipLimitIsReportedButEmailLimitIsSilent() {
        ipAllowed = false;
        assertThatThrownBy(() -> requestService.execute(command("a@teste.com"))).isInstanceOf(SignupRateLimitedException.class);

        ipAllowed = true;
        emailAllowed = false;
        requestService.execute(command("a@teste.com"));

        assertThat(pendingByTokenHash).isEmpty();
        assertThat(mails).isEmpty();
    }

    @Test
    void mailFailureDoesNotBreakTheRequest() {
        mailFails = true;

        requestService.execute(command("novo@teste.com"));

        assertThat(pendingByTokenHash).hasSize(1);
    }

    @Test
    void withoutMailChannelNothingIsStored() {
        RequestSignupService noMail = new RequestSignupService(loadUser, savePending, hasher, tokens, throttle,
                (SignupMailPort) null, clock, Duration.ofHours(24), "2026-12", WEB, "/login");

        noMail.execute(command("novo@teste.com"));

        assertThat(pendingByTokenHash).isEmpty();
    }

    @Test
    void confirmCreatesActiveManagerAccountGroupAndWelcomeMail() {
        requestService.execute(command("novo@teste.com"));

        ConfirmSignupResult result = confirmService.execute(new ConfirmSignupCommand("token-1"));

        assertThat(result.groupSlug()).isEqualTo("racha-do-bairro");
        UserAccount user = usersByEmail.get("novo@teste.com");
        assertThat(user.canLogin()).isTrue();
        assertThat(user.passwordHash()).isEqualTo("bcrypt(senha-segura-123)");
        assertThat(memberships).hasSize(1);
        assertThat(memberships.get(0).role()).isEqualTo(GroupRole.MANAGER);
        assertThat(memberships.get(0).active()).isTrue();
        assertThat(pendingByTokenHash.get("h(token-1)").confirmedAt()).isEqualTo(NOW);
        assertThat(mails).contains("WELCOME:novo@teste.com:Racha do Bairro:" + WEB + "/login");
    }

    @Test
    void confirmLinkIsSingleUse() {
        requestService.execute(command("novo@teste.com"));
        confirmService.execute(new ConfirmSignupCommand("token-1"));

        assertThatThrownBy(() -> confirmService.execute(new ConfirmSignupCommand("token-1")))
                .isInstanceOf(SignupLinkInvalidException.class);
    }

    @Test
    void unknownOrExpiredLinkIsInvalid() {
        assertThatThrownBy(() -> confirmService.execute(new ConfirmSignupCommand("nao-existe")))
                .isInstanceOf(SignupLinkInvalidException.class);

        requestService.execute(command("novo@teste.com"));
        Clock later = Clock.fixed(NOW.plus(Duration.ofHours(25)), ZoneOffset.UTC);
        ConfirmSignupService lateService = new ConfirmSignupService(loadPending, savePending, loadUser, saveUser,
                saveMembership, tokens, provisioner, mail, later, WEB, "/login");

        assertThatThrownBy(() -> lateService.execute(new ConfirmSignupCommand("token-1")))
                .isInstanceOf(SignupLinkInvalidException.class);
        assertThat(usersByEmail).isEmpty();
    }

    @Test
    void confirmFailsWhenTheEmailGotAnAccountInTheMeantime() {
        requestService.execute(command("novo@teste.com"));
        usersByEmail.put("novo@teste.com", UserAccount.invite(UserId.newId(), new Email("novo@teste.com"), "Outro").activate("hash"));

        assertThatThrownBy(() -> confirmService.execute(new ConfirmSignupCommand("token-1")))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
        assertThat(memberships).isEmpty();
    }

    @Test
    void welcomeMailFailureDoesNotUndoTheSignup() {
        requestService.execute(command("novo@teste.com"));
        SignupMailPort failing = new SignupMailPort() {
            @Override
            public void sendConfirmation(Email to, String fullName, String link, Instant expiresAt) {
            }

            @Override
            public void sendWelcome(Email to, String fullName, String groupName, String loginLink) {
                throw new IllegalStateException("smtp fora do ar");
            }

            @Override
            public void sendAlreadyRegistered(Email to, String fullName, String loginLink) {
            }
        };
        ConfirmSignupService service = new ConfirmSignupService(loadPending, savePending, loadUser, saveUser,
                saveMembership, tokens, provisioner, failing, clock, WEB, "/login");

        assertThat(service.execute(new ConfirmSignupCommand("token-1")).groupSlug()).isEqualTo("racha-do-bairro");
        assertThat(usersByEmail).containsKey("novo@teste.com");
    }
}
