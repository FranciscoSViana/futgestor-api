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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class InvitationEndpointIntegrationTest {

    private static final GroupId GROUP_ONE = new GroupId(UUID.fromString("00000000-0000-0000-0000-0000000000a5"));
    private static final GroupId GROUP_TWO = new GroupId(UUID.fromString("00000000-0000-0000-0000-0000000000a6"));
    private static final String PASSWORD = "senha-segura-123";
    private static final String INVITE_URL = "/api/v1/g/inv-um/invitations";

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
    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        cleanUp();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
        insertGroup(GROUP_ONE, "inv-um");
        insertGroup(GROUP_TWO, "inv-dois");
        createUser("gestor@it.test", GROUP_ONE, GroupRole.MANAGER);
        createUser("membro@it.test", GROUP_ONE, GroupRole.MEMBER);
        createUser("outro@it.test", GROUP_TWO, GroupRole.MANAGER);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM invitation WHERE group_id IN (?, ?)", GROUP_ONE.value(), GROUP_TWO.value());
        jdbc.update("DELETE FROM group_membership WHERE group_id IN (?, ?)", GROUP_ONE.value(), GROUP_TWO.value());
        jdbc.update("DELETE FROM app_user WHERE email LIKE '%@it.test'");
        jdbc.update("DELETE FROM football_group WHERE id IN (?, ?)", GROUP_ONE.value(), GROUP_TWO.value());
    }

    private void insertGroup(GroupId id, String slug) {
        jdbc.update("""
                INSERT INTO football_group (id, slug, name, active, primary_color, secondary_color, accent_color)
                VALUES (?, ?, ?, true, '#1B3FA0', '#D5202A', '#B8BEC6')
                """, id.value(), slug, "Grupo " + slug);
    }

    private void createUser(String email, GroupId group, GroupRole role) {
        UserAccount account = saveUserPort.save(UserAccount.invite(UserId.newId(), new Email(email), "Pessoa")
                .activate(passwordHasherPort.hash(PASSWORD)));
        saveMembershipPort.save(new GroupMembership(account.id(), group, role, true));
    }

    private MockHttpSession login(String email) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    private static String inviteBody(String email, String role) {
        return "{\"email\":\"" + email + "\",\"fullName\":\"Novo Membro\",\"role\":\"" + role + "\"}";
    }

    private long invitationCount() {
        return jdbc.queryForObject("SELECT count(*) FROM invitation WHERE group_id = ?", Long.class, GROUP_ONE.value());
    }

    @Test
    void managerInvitesAndTheGuestAcceptsLogsInAndSeesTheRoleInTheGroup() throws Exception {
        String response = mvc.perform(post(INVITE_URL).session(login("gestor@it.test")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inviteBody("novo@it.test", "MEMBER")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.expiresAt").exists())
                .andReturn().getResponse().getContentAsString();

        JsonNode json = objectMapper.readTree(response);
        String token = json.get("token").asString();
        assertThat(token).matches("[A-Za-z0-9_-]{43}");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM invitation WHERE token_hash = ?", Long.class, token))
                .isZero();

        mvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isNoContent());

        MockHttpSession guest = login("novo@it.test");
        mvc.perform(get("/api/v1/g/inv-um/me").session(guest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MEMBER"));
    }

    @Test
    void ordinaryMemberCannotInviteAndNothingIsCreated() throws Exception {
        mvc.perform(post(INVITE_URL).session(login("membro@it.test")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inviteBody("novo@it.test", "MEMBER")))
                .andExpect(status().isForbidden());

        assertThat(invitationCount()).isZero();
    }

    @Test
    void managerOfAnotherGroupCannotInviteIntoThisOne() throws Exception {
        mvc.perform(post(INVITE_URL).session(login("outro@it.test")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inviteBody("novo@it.test", "MEMBER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));

        assertThat(invitationCount()).isZero();
    }

    @Test
    void missingCsrfTokenIsRejectedEvenForTheManager() throws Exception {
        mvc.perform(post(INVITE_URL).session(login("gestor@it.test"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inviteBody("novo@it.test", "MEMBER")))
                .andExpect(status().isForbidden());

        assertThat(invitationCount()).isZero();
    }

    @Test
    void withoutLoginTheEndpointIs401() throws Exception {
        mvc.perform(post(INVITE_URL).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inviteBody("novo@it.test", "MEMBER")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidEmailAndInvalidRoleAre400() throws Exception {
        MockHttpSession manager = login("gestor@it.test");

        mvc.perform(post(INVITE_URL).session(manager).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inviteBody("isto-nao-e-email", "MEMBER")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(post(INVITE_URL).session(manager).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inviteBody("novo@it.test", "DONO")))
                .andExpect(status().isBadRequest());

        assertThat(invitationCount()).isZero();
    }

    @Test
    void invitingSomeoneWhoAlreadyBelongsToTheGroupIsAConflict() throws Exception {
        mvc.perform(post(INVITE_URL).session(login("gestor@it.test")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inviteBody("membro@it.test", "MEMBER")))
                .andExpect(status().isConflict());

        assertThat(invitationCount()).isZero();
    }
}
