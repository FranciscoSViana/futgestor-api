package com.futgestorapi.integration;

import com.futgestorapi.identity.application.port.out.PasswordHasherPort;
import com.futgestorapi.identity.application.port.out.SaveMembershipPort;
import com.futgestorapi.identity.application.port.out.SaveUserPort;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class AuthenticationIntegrationTest {

    private static final GroupId GROUP = new GroupId(UUID.fromString("00000000-0000-0000-0000-0000000000a2"));
    private static final String PASSWORD = "senha-segura-123";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private SaveUserPort saveUserPort;
    @Autowired
    private SaveMembershipPort saveMembershipPort;
    @Autowired
    private PasswordHasherPort passwordHasherPort;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        cleanUp();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
        jdbc.update("""
                INSERT INTO football_group (id, slug, name, active, primary_color, secondary_color, accent_color)
                VALUES (?, 'auth-grupo', 'Grupo Autenticação', true, '#1B3FA0', '#D5202A', '#B8BEC6')
                """, GROUP.value());

        UserAccount manager = saveUserPort.save(
                UserAccount.invite(UserId.newId(), new Email("login@it.test"), "Pessoa Login")
                        .activate(passwordHasherPort.hash(PASSWORD)));
        saveMembershipPort.save(new GroupMembership(manager.id(), GROUP, GroupRole.MANAGER, true));
        saveUserPort.save(UserAccount.invite(UserId.newId(), new Email("pendente@it.test"), "Pendente"));
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM group_membership WHERE group_id = ?", GROUP.value());
        jdbc.update("DELETE FROM app_user WHERE email LIKE '%@it.test'");
        jdbc.update("DELETE FROM football_group WHERE id = ?", GROUP.value());
    }

    private static String credentials(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private MockHttpSession loginAsManager() throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("login@it.test", PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void loginCreatesASessionAndMeReturnsTheUserWithHisGroups() throws Exception {
        MvcResult login = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("LOGIN@it.test", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("login@it.test"))
                .andExpect(jsonPath("$.memberships[0].role").value("MANAGER"))
                .andExpect(jsonPath("$.memberships[0].groupSlug").value("auth-grupo")) // NOVO
                .andExpect(jsonPath("$.memberships[0].groupName").value("Grupo Autenticação")) // NOVO
                .andReturn();

        assertThat(login.getResponse().getContentAsString()).doesNotContain("$2").doesNotContain(PASSWORD);
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mvc.perform(get("/api/v1/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Pessoa Login"))
                .andExpect(jsonPath("$.memberships[0].groupSlug").value("auth-grupo")); // NOVO
    }

    @Test
    void wrongPasswordUnknownEmailAndPendingAccountAllGet401() throws Exception {
        for (String body : new String[]{
                credentials("login@it.test", "senha-errada-999"),
                credentials("ninguem@it.test", PASSWORD),
                credentials("pendente@it.test", PASSWORD)}) {
            mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void blankCredentialsAre400AndNeverReachAuthentication() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void meWithoutSessionIs401() throws Exception {
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutNeedsTheCsrfTokenAndThenEndsWith204() throws Exception {
        MockHttpSession session = loginAsManager();

        mvc.perform(post("/api/v1/auth/logout").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
    }

    @Test
    void publicInvitationEndpointNeedsNeitherSessionNorCsrf() throws Exception {
        mvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"nao-existe\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isNotFound());
    }
}