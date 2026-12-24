package com.futgestorapi.integration;

import com.futgestorapi.identity.application.port.out.SignupMailPort;
import com.futgestorapi.identity.domain.model.Email;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SignupEndpointIntegrationTest extends EndpointTestSupport {

    private static final String SIGNUPS = "/api/v1/public/signups";
    private static final AtomicInteger NEXT_IP = new AtomicInteger(1);

    static final class CapturingSignupMail implements SignupMailPort {
        final List<String> kinds = new ArrayList<>();
        final List<String> addresses = new ArrayList<>();
        final List<String> links = new ArrayList<>();

        @Override
        public synchronized void sendConfirmation(Email to, String fullName, String link, Instant expiresAt) {
            kinds.add("CONFIRM");
            addresses.add(to.value());
            links.add(link);
        }

        @Override
        public synchronized void sendWelcome(Email to, String fullName, String groupName, String loginLink) {
            kinds.add("WELCOME");
            addresses.add(to.value());
            links.add(loginLink);
        }

        @Override
        public synchronized void sendAlreadyRegistered(Email to, String fullName, String loginLink) {
            kinds.add("EXISTS");
            addresses.add(to.value());
            links.add(loginLink);
        }

        synchronized String lastOf(String kind, String address) {
            for (int i = kinds.size() - 1; i >= 0; i--) {
                if (kinds.get(i).equals(kind) && addresses.get(i).equals(address)) {
                    return links.get(i);
                }
            }
            return null;
        }
    }

    @TestConfiguration
    static class Mail {
        @Bean
        CapturingSignupMail capturingSignupMail() {
            return new CapturingSignupMail();
        }
    }

    @Autowired
    private CapturingSignupMail mail;

    @Autowired
    private JdbcTemplate jdbc;

    private static String body(String email, String password, String group, boolean terms) {
        return "{\"fullName\":\"Francisco Teste\",\"email\":\"" + email + "\",\"password\":\"" + password
                + "\",\"groupName\":\"" + group + "\",\"acceptedTerms\":" + terms + "}";
    }

    private static String uniqueEmail() {
        return "novo-" + UUID.randomUUID().toString().substring(0, 8) + "@signup.test";
    }

    private ResultActions signup(String json) throws Exception {
        String ip = "198.51.100." + NEXT_IP.getAndIncrement();
        return mvc.perform(post(SIGNUPS).contentType(MediaType.APPLICATION_JSON).content(json)
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                }));
    }

    private ResultActions confirm(String token) throws Exception {
        return mvc.perform(post(SIGNUPS + "/confirm").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\"}"));
    }

    private static String tokenOf(String link) {
        return link.substring(link.indexOf("token=") + "token=".length());
    }

    @Test
    void fullFlowCreatesGroupAndManagerWhoCanLogIn() throws Exception {
        String email = uniqueEmail();
        String groupName = "Racha Integracao " + UUID.randomUUID().toString().substring(0, 6);

        signup(body(email, PASSWORD, groupName, true)).andExpect(status().isAccepted());

        String link = mail.lastOf("CONFIRM", email);
        assertThat(link).contains("/cadastro/confirmar?token=");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM app_user WHERE email = ?", Integer.class, email)).isZero();
        String storedHash = jdbc.queryForObject("SELECT token_hash FROM pending_signup WHERE email = ?", String.class, email);
        assertThat(storedHash).hasSize(64).isNotEqualTo(tokenOf(link));

        String json = confirm(tokenOf(link)).andExpect(status().isOk())
                .andExpect(jsonPath("$.groupName").value(groupName))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String slug = JsonPath.read(json, "$.groupSlug");

        Integer managers = jdbc.queryForObject("""
                SELECT count(*) FROM group_membership m
                  JOIN app_user u ON u.id = m.user_id
                  JOIN football_group g ON g.id = m.group_id
                 WHERE u.email = ? AND g.slug = ? AND m.role = 'MANAGER' AND m.active
                """, Integer.class, email, slug);
        assertThat(managers).isEqualTo(1);
        assertThat(mail.lastOf("WELCOME", email)).isNotNull();

        var session = login(email);
        getAs(session, "/api/v1/auth/me").andExpect(status().isOk());
    }

    @Test
    void confirmationLinkWorksOnlyOnce() throws Exception {
        String email = uniqueEmail();
        signup(body(email, PASSWORD, "Racha Uma Vez", true)).andExpect(status().isAccepted());
        String token = tokenOf(mail.lastOf("CONFIRM", email));

        confirm(token).andExpect(status().isOk());
        confirm(token).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("SIGNUP_LINK_INVALID"));
    }

    @Test
    void unknownTokenIsRejected() throws Exception {
        confirm("token-que-nao-existe").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("SIGNUP_LINK_INVALID"));
    }

    @Test
    void slugGetsASuffixWhenTheNameIsAlreadyTaken() throws Exception {
        String name = "Mesmo Nome " + UUID.randomUUID().toString().substring(0, 6);
        String first = uniqueEmail();
        String second = uniqueEmail();
        signup(body(first, PASSWORD, name, true)).andExpect(status().isAccepted());
        signup(body(second, PASSWORD, name, true)).andExpect(status().isAccepted());

        String slugOne = JsonPath.read(confirm(tokenOf(mail.lastOf("CONFIRM", first))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8), "$.groupSlug");
        String slugTwo = JsonPath.read(confirm(tokenOf(mail.lastOf("CONFIRM", second))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8), "$.groupSlug");

        assertThat(slugTwo).isEqualTo(slugOne + "-2");
    }

    @Test
    void existingEmailGetsTheSameAnswerAndAnAlreadyRegisteredMail() throws Exception {
        Tenant tenant = newTenant();

        signup(body(tenant.managerEmail(), PASSWORD, "Outro Grupo", true)).andExpect(status().isAccepted());

        assertThat(mail.lastOf("EXISTS", tenant.managerEmail())).isNotNull();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM pending_signup WHERE email = ?", Integer.class, tenant.managerEmail())).isZero();
    }

    @Test
    void termsAreMandatory() throws Exception {
        signup(body(uniqueEmail(), PASSWORD, "Sem Termos", false)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("SIGNUP_TERMS_NOT_ACCEPTED"));
    }

    @Test
    void weakPasswordIsRejected() throws Exception {
        signup(body(uniqueEmail(), "curta", "Senha Fraca", true)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("WEAK_PASSWORD"));
    }

    @Test
    void invalidBodyIsRejectedWith400() throws Exception {
        signup("{\"fullName\":\"\",\"email\":\"nao-e-email\",\"password\":\"x\",\"groupName\":\"\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void ipLimitAnswersWithTheRateLimitCode() throws Exception {
        String sameIp = "192.0.2.77";
        for (int i = 0; i < 10; i++) {
            mvc.perform(post(SIGNUPS).contentType(MediaType.APPLICATION_JSON)
                            .content(body(uniqueEmail(), PASSWORD, "Racha Limite " + i, true))
                            .with(request -> {
                                request.setRemoteAddr(sameIp);
                                return request;
                            }))
                    .andExpect(status().isAccepted());
        }

        mvc.perform(post(SIGNUPS).contentType(MediaType.APPLICATION_JSON)
                        .content(body(uniqueEmail(), PASSWORD, "Racha Limite 11", true))
                        .with(request -> {
                            request.setRemoteAddr(sameIp);
                            return request;
                        }))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("SIGNUP_RATE_LIMITED"));
    }

    @Test
    void purgeEndpointRequiresTheSchedulerSecret() throws Exception {
        mvc.perform(post("/api/v1/internal/signups/purge")).andExpect(status().isForbidden());
    }
}
