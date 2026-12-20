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

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class TenantIsolationIntegrationTest {

    private static final GroupId GROUP_ONE = new GroupId(UUID.fromString("00000000-0000-0000-0000-0000000000a3"));
    private static final GroupId GROUP_TWO = new GroupId(UUID.fromString("00000000-0000-0000-0000-0000000000a4"));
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
        insertGroup(GROUP_ONE, "iso-um");
        insertGroup(GROUP_TWO, "iso-dois");
        createUser("ana@it.test", "Ana", GROUP_ONE, GroupRole.MANAGER);
        createUser("beto@it.test", "Beto", GROUP_TWO, GroupRole.MEMBER);
    }

    @AfterEach
    void cleanUp() {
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

    private void createUser(String email, String name, GroupId group, GroupRole role) {
        UserAccount account = saveUserPort.save(UserAccount.invite(UserId.newId(), new Email(email), name)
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

    @Test
    void memberSeesHisRoleInHisOwnGroup() throws Exception {
        mvc.perform(get("/api/v1/g/iso-um/me").session(login("ana@it.test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MANAGER"))
                .andExpect(jsonPath("$.groupSlug").value("iso-um"))
                .andExpect(jsonPath("$.groupId").value(GROUP_ONE.value().toString()));
    }

    @Test
    void personCannotEnterAnotherGroupEvenKnowingItsSlug() throws Exception {
        MockHttpSession ana = login("ana@it.test");

        mvc.perform(get("/api/v1/g/iso-dois/me").session(ana))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
    }

    @Test
    void isolationWorksInBothDirections() throws Exception {
        MockHttpSession beto = login("beto@it.test");

        mvc.perform(get("/api/v1/g/iso-dois/me").session(beto))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MEMBER"));
        mvc.perform(get("/api/v1/g/iso-um/me").session(beto)).andExpect(status().isForbidden());
    }

    @Test
    void unknownGroupIs404() throws Exception {
        mvc.perform(get("/api/v1/g/nao-existe/me").session(login("ana@it.test")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GROUP_NOT_FOUND"));
    }

    @Test
    void inactiveGroupIsTreatedAsNotFoundEvenForItsMembers() throws Exception {
        jdbc.update("UPDATE football_group SET active = false WHERE id = ?", GROUP_TWO.value());

        mvc.perform(get("/api/v1/g/iso-dois/me").session(login("beto@it.test")))
                .andExpect(status().isNotFound());
    }

    @Test
    void withoutLoginTheGroupAreaIs401() throws Exception {
        mvc.perform(get("/api/v1/g/iso-um/me")).andExpect(status().isUnauthorized());
    }
}
