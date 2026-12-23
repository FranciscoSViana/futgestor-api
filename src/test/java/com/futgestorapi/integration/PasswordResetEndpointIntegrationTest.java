package com.futgestorapi.integration;

import com.futgestorapi.identity.application.port.out.RecoveryDeliveryPort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.RecoveryChannel;
import com.futgestorapi.identity.domain.model.UserId;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.core.userdetails.User;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SuppressWarnings({"rawtypes", "unchecked"})
class PasswordResetEndpointIntegrationTest extends EndpointTestSupport {

    private static final String NEW_PASSWORD = "nova-senha-4567";
    private static final String REQUEST_URL = "/api/v1/public/password-reset/request";
    private static final String CONFIRM_URL = "/api/v1/public/password-reset/confirm";

    /**
     * Canal de mentira que só guarda o que "enviaria": e-mail e Telegram, para provar que canais se encaixam.
     */
    static final class CapturingDelivery implements RecoveryDeliveryPort {
        final RecoveryChannel channel;
        final List<String> emails = new ArrayList<>();
        final List<String> links = new ArrayList<>();

        CapturingDelivery(RecoveryChannel channel) {
            this.channel = channel;
        }

        @Override
        public RecoveryChannel channel() {
            return channel;
        }

        @Override
        public synchronized void deliver(UserId userId, Email email, String fullName, String link, Instant expiresAt) {
            emails.add(email.value());
            links.add(link);
        }

        synchronized String lastLinkTo(String address) {
            for (int i = emails.size() - 1; i >= 0; i--) {
                if (emails.get(i).equals(address)) {
                    return links.get(i);
                }
            }
            return null;
        }
    }

    @TestConfiguration
    static class Channels {
        @Bean
        CapturingDelivery capturingEmail() {
            return new CapturingDelivery(RecoveryChannel.EMAIL);
        }

        @Bean
        CapturingDelivery capturingTelegram() {
            return new CapturingDelivery(RecoveryChannel.TELEGRAM);
        }
    }

    @Autowired
    @Qualifier("capturingEmail")
    private CapturingDelivery email;

    @Autowired
    @Qualifier("capturingTelegram")
    private CapturingDelivery telegram;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SessionRepository sessions;

    private UUID linkMember(Tenant tenant, String userEmail) {
        UUID userId = jdbc.queryForObject("SELECT id FROM app_user WHERE email = ?", UUID.class, userEmail);
        UUID memberId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO member (id, group_id, full_name, playing_position, joined_on, status, linked_user_id)
                VALUES (?, ?, 'Comum Teste', 'OUTFIELD', CURRENT_DATE, 'ACTIVE', ?)
                """, memberId, tenant.groupId(), userId);
        return memberId;
    }

    private ResultActions issue(MockHttpSession manager, Tenant tenant, UUID memberId, String body) throws Exception {
        return postJson(manager, tenant.path("/members/" + memberId + "/password-reset"), body);
    }

    private ResultActions publicPost(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private int loginStatus(String address, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + address + "\",\"password\":\"" + password + "\"}"))
                .andReturn().getResponse().getStatus();
    }

    private static String tokenOf(String link) {
        return link.substring(link.indexOf("token=") + "token=".length());
    }

    private String issuedToken(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8), "$.token");
    }

    private ResultActions confirm(String token, String password) throws Exception {
        return publicPost(CONFIRM_URL, "{\"token\":\"" + token + "\",\"password\":\"" + password + "\"}");
    }

    @Test
    void managerLinkChangesThePasswordAndTheOldOneStopsWorking() throws Exception {
        Tenant tenant = newTenant();
        UUID memberId = linkMember(tenant, tenant.memberEmail());
        MockHttpSession manager = login(tenant.managerEmail());

        ResultActions created = issue(manager, tenant, memberId, "{}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.channel").value("MANUAL"))
                .andExpect(jsonPath("$.delivered").value(false))
                .andExpect(jsonPath("$.token").isNotEmpty());
        String token = issuedToken(created);

        confirm(token, NEW_PASSWORD).andExpect(status().isNoContent());

        assertThat(loginStatus(tenant.memberEmail(), PASSWORD)).isEqualTo(401);
        assertThat(loginStatus(tenant.memberEmail(), NEW_PASSWORD)).isEqualTo(200);
    }

    @Test
    void theLinkWorksOnlyOnce() throws Exception {
        Tenant tenant = newTenant();
        UUID memberId = linkMember(tenant, tenant.memberEmail());
        String token = issuedToken(issue(login(tenant.managerEmail()), tenant, memberId, "{}"));

        confirm(token, NEW_PASSWORD).andExpect(status().isNoContent());

        confirm(token, "mais-uma-senha-789")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PASSWORD_RESET_LINK_INVALID"));
    }

    @Test
    void weakPasswordIsRefusedAndTheLinkStaysUsable() throws Exception {
        Tenant tenant = newTenant();
        UUID memberId = linkMember(tenant, tenant.memberEmail());
        String token = issuedToken(issue(login(tenant.managerEmail()), tenant, memberId, "{}"));

        confirm(token, "curta")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("WEAK_PASSWORD"));

        confirm(token, NEW_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void theTokenIsNeverStoredOnlyItsHash() throws Exception {
        Tenant tenant = newTenant();
        UUID memberId = linkMember(tenant, tenant.memberEmail());
        String token = issuedToken(issue(login(tenant.managerEmail()), tenant, memberId, "{}"));

        Integer plain = jdbc.queryForObject(
                "SELECT count(*) FROM password_reset_token WHERE token_hash = ?", Integer.class, token);
        Integer hashed = jdbc.queryForObject("""
                SELECT count(*) FROM password_reset_token t JOIN app_user u ON u.id = t.user_id
                WHERE u.email = ? AND length(t.token_hash) = 64
                """, Integer.class, tenant.memberEmail());

        assertThat(plain).isZero();
        assertThat(hashed).isEqualTo(1);
    }

    @Test
    void emailChannelDeliversToThePersonAndTheManagerNeverSeesTheLink() throws Exception {
        Tenant tenant = newTenant();
        UUID memberId = linkMember(tenant, tenant.memberEmail());

        issue(login(tenant.managerEmail()), tenant, memberId, "{\"channel\":\"EMAIL\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.delivered").value(true))
                .andExpect(jsonPath("$.token").doesNotExist());

        String link = email.lastLinkTo(tenant.memberEmail());
        assertThat(link).contains("/redefinir-senha?token=");
        confirm(tokenOf(link), NEW_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void anotherChannelPlugsInThroughTheSamePort() throws Exception {
        Tenant tenant = newTenant();
        UUID memberId = linkMember(tenant, tenant.memberEmail());

        issue(login(tenant.managerEmail()), tenant, memberId, "{\"channel\":\"TELEGRAM\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.delivered").value(true));

        assertThat(telegram.lastLinkTo(tenant.memberEmail())).isNotNull();
        assertThat(email.lastLinkTo(tenant.memberEmail())).isNull();
    }

    @Test
    void aChannelWithoutAnAdapterIsRefused() throws Exception {
        Tenant tenant = newTenant();
        UUID memberId = linkMember(tenant, tenant.memberEmail());

        issue(login(tenant.managerEmail()), tenant, memberId, "{\"channel\":\"WHATSAPP\"}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("RECOVERY_CHANNEL_UNAVAILABLE"));
    }

    @Test
    void manualLinkIsRefusedForAnotherManagerOfTheGroup() throws Exception {
        Tenant tenant = newTenant();
        UUID managerMemberId = linkMember(tenant, tenant.managerEmail());

        issue(login(tenant.managerEmail()), tenant, managerMemberId, "{}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("MANUAL_RECOVERY_NOT_ALLOWED"));
    }

    @Test
    void aCommonMemberCannotGenerateLinks() throws Exception {
        Tenant tenant = newTenant();
        UUID memberId = linkMember(tenant, tenant.memberEmail());

        issue(login(tenant.memberEmail()), tenant, memberId, "{}").andExpect(status().isForbidden());
    }

    @Test
    void aManagerCannotReachAMemberOfAnotherGroup() throws Exception {
        Tenant mine = newTenant();
        Tenant other = newTenant();
        UUID foreignMember = linkMember(other, other.memberEmail());

        issue(login(mine.managerEmail()), mine, foreignMember, "{}").andExpect(status().isNotFound());
    }

    @Test
    void aMemberWithoutAnAccountIsRefused() throws Exception {
        Tenant tenant = newTenant();
        UUID memberId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO member (id, group_id, full_name, playing_position, joined_on, status)
                VALUES (?, ?, 'Sem Conta', 'OUTFIELD', CURRENT_DATE, 'ACTIVE')
                """, memberId, tenant.groupId());

        issue(login(tenant.managerEmail()), tenant, memberId, "{}")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("MEMBER_WITHOUT_ACCOUNT"));
    }

    @Test
    void selfServiceRequestSendsALinkByEmailAndAnswersTheSameForUnknownAddresses() throws Exception {
        Tenant tenant = newTenant();
        String unknown = "ninguem-" + UUID.randomUUID() + "@web.test";

        publicPost(REQUEST_URL, "{\"email\":\"" + tenant.memberEmail() + "\"}").andExpect(status().isAccepted());
        publicPost(REQUEST_URL, "{\"email\":\"" + unknown + "\"}").andExpect(status().isAccepted());

        String link = email.lastLinkTo(tenant.memberEmail());
        assertThat(link).isNotNull();
        assertThat(email.lastLinkTo(unknown)).isNull();

        confirm(tokenOf(link), NEW_PASSWORD).andExpect(status().isNoContent());
        assertThat(loginStatus(tenant.memberEmail(), NEW_PASSWORD)).isEqualTo(200);
    }

    @Test
    void selfServiceRequestIsLimitedPerEmail() throws Exception {
        Tenant tenant = newTenant();
        int before = email.emails.size();

        for (int i = 0; i < 5; i++) {
            publicPost(REQUEST_URL, "{\"email\":\"" + tenant.memberEmail() + "\"}").andExpect(status().isAccepted());
        }

        assertThat(email.emails.size() - before).isEqualTo(3);
    }

    @Test
    void aNewRequestInvalidatesThePreviousLink() throws Exception {
        Tenant tenant = newTenant();
        publicPost(REQUEST_URL, "{\"email\":\"" + tenant.memberEmail() + "\"}").andExpect(status().isAccepted());
        String first = tokenOf(email.lastLinkTo(tenant.memberEmail()));
        publicPost(REQUEST_URL, "{\"email\":\"" + tenant.memberEmail() + "\"}").andExpect(status().isAccepted());
        String second = tokenOf(email.lastLinkTo(tenant.memberEmail()));

        confirm(first, NEW_PASSWORD).andExpect(status().isUnprocessableEntity());
        confirm(second, NEW_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void invalidEmailFormatIsRejectedByValidation() throws Exception {
        publicPost(REQUEST_URL, "{\"email\":\"isso-nao-e-email\"}").andExpect(status().isBadRequest());
    }

    @Test
    void resettingThePasswordEndsTheOpenSessionsOfTheAccount() throws Exception {
        Tenant tenant = newTenant();
        UUID memberId = linkMember(tenant, tenant.memberEmail());
        String sessionId = openSessionFor(tenant.memberEmail());
        assertThat(sessions.findById(sessionId)).isNotNull();

        String token = issuedToken(issue(login(tenant.managerEmail()), tenant, memberId, "{}"));
        confirm(token, NEW_PASSWORD).andExpect(status().isNoContent());

        assertThat(sessions.findById(sessionId)).isNull();
    }

    private String openSessionFor(String address) {
        User principal = new User(address, "x", AuthorityUtils.NO_AUTHORITIES);
        SecurityContextImpl context = new SecurityContextImpl(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
        Session session = sessions.createSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", context);
        session.setAttribute(FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME, address);
        sessions.save(session);
        return session.getId();
    }
}
