package com.futgestorapi.integration;

import com.futgestorapi.identity.application.port.out.PasswordHasherPort;
import com.futgestorapi.identity.application.port.out.SaveMembershipPort;
import com.futgestorapi.identity.application.port.out.SaveUserPort;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class MemberEndpointIntegrationTest {

    private static final GroupId GROUP_ONE = new GroupId(UUID.fromString("00000000-0000-0000-0000-0000000000b1"));
    private static final GroupId GROUP_TWO = new GroupId(UUID.fromString("00000000-0000-0000-0000-0000000000b2"));
    private static final String PASSWORD = "senha-segura-123";
    private static final String MEMBERS = "/api/v1/g/mem-um/members";
    private static final String MEMBERS_OF_GROUP_TWO = "/api/v1/g/mem-dois/members";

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
        insertGroup(GROUP_ONE, "mem-um");
        insertGroup(GROUP_TWO, "mem-dois");
        createUser("gestor@it.test", "Gestor", GROUP_ONE, GroupRole.MANAGER);
        createUser("comum@it.test", "Comum", GROUP_ONE, GroupRole.MEMBER);
        createUser("outro@it.test", "Outro", GROUP_TWO, GroupRole.MANAGER);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM member WHERE group_id IN (?, ?)", GROUP_ONE.value(), GROUP_TWO.value());
        jdbc.update("DELETE FROM group_membership WHERE group_id IN (?, ?)", GROUP_ONE.value(), GROUP_TWO.value());
        jdbc.update("DELETE FROM app_user WHERE email LIKE '%@it.test'");
        jdbc.update("DELETE FROM football_group WHERE id IN (?, ?)", GROUP_ONE.value(), GROUP_TWO.value());
    }

    // ---------- fixtures ----------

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

    private UUID userIdOf(String email) {
        return jdbc.queryForObject("SELECT id FROM app_user WHERE email = ?", UUID.class, email);
    }

    private void insertMemberRow(UUID id, GroupId group, UUID linkedUser, String phone) {
        jdbc.update("""
                INSERT INTO member (id, group_id, full_name, phone, playing_position, joined_on, status, linked_user_id)
                VALUES (?, ?, 'Linha SQL', ?, 'OUTFIELD', DATE '2020-01-05', 'ACTIVE', ?)
                """, id, group.value(), phone, linkedUser);
    }

    private int countMembers(GroupId group) {
        return jdbc.queryForObject("SELECT count(*) FROM member WHERE group_id = ?", Integer.class, group.value());
    }

    private MockHttpSession login(String email) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    private static String registerBody(String name, String position) {
        return "{\"fullName\":\"" + name + "\",\"position\":\"" + position + "\"}";
    }

    private static String updateBody(String name, String position) {
        return "{\"fullName\":\"" + name + "\",\"phone\":\"(98) 99123-4567\",\"position\":\"" + position
                + "\",\"joinedOn\":\"2005-03-12\",\"notes\":\"Capitao\"}";
    }

    private String register(MockHttpSession session, String name) throws Exception {
        String body = mvc.perform(post(MEMBERS).session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody(name, "OUTFIELD")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(body, "$.id");
    }

    private void changeStatus(MockHttpSession session, String id, String action) throws Exception {
        mvc.perform(post(MEMBERS + "/" + id + "/status").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"action\":\"" + action + "\"}"));
    }

    // ---------- endpoints ----------

    @Test
    void managerRegistersAndEveryoneInTheGroupCanRead() throws Exception {
        MockHttpSession manager = login("gestor@it.test");
        MockHttpSession ordinary = login("comum@it.test");

        mvc.perform(post(MEMBERS).session(manager).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("Joao Silva", "GOALKEEPER")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Joao Silva"))
                .andExpect(jsonPath("$.position").value("GOALKEEPER"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.hasLogin").value(false))
                .andExpect(jsonPath("$.groupId").doesNotExist());

        mvc.perform(get(MEMBERS).session(ordinary))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Joao Silva"));
        assertThat(countMembers(GROUP_ONE)).isEqualTo(1);
    }

    @Test
    void ordinaryMemberCanReadButCannotWrite() throws Exception {
        MockHttpSession manager = login("gestor@it.test");
        MockHttpSession ordinary = login("comum@it.test");
        String id = register(manager, "Joao Silva");

        mvc.perform(get(MEMBERS + "/" + id).session(ordinary)).andExpect(status().isOk());

        mvc.perform(post(MEMBERS).session(ordinary).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("Intruso", "OUTFIELD")))
                .andExpect(status().isForbidden());
        mvc.perform(put(MEMBERS + "/" + id).session(ordinary).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("Hackeado", "OUTFIELD")))
                .andExpect(status().isForbidden());
        mvc.perform(post(MEMBERS + "/" + id + "/status").session(ordinary).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"DEACTIVATE\"}"))
                .andExpect(status().isForbidden());

        assertThat(countMembers(GROUP_ONE)).isEqualTo(1);
        mvc.perform(get(MEMBERS + "/" + id).session(manager))
                .andExpect(jsonPath("$.fullName").value("Joao Silva"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void managerOfAnotherGroupIsKeptOutOfThisGroupsMembers() throws Exception {
        MockHttpSession other = login("outro@it.test");

        mvc.perform(get(MEMBERS).session(other))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));
        mvc.perform(post(MEMBERS).session(other).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("Intruso", "OUTFIELD")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_GROUP_MEMBER"));

        assertThat(countMembers(GROUP_ONE)).isZero();
    }

    @Test
    void memberOfAnotherGroupIsNotFoundEvenForAManagerUsingHisOwnSlug() throws Exception {
        String id = register(login("gestor@it.test"), "Joao Silva");
        MockHttpSession other = login("outro@it.test");

        mvc.perform(get(MEMBERS_OF_GROUP_TWO + "/" + id).session(other))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
        mvc.perform(put(MEMBERS_OF_GROUP_TWO + "/" + id).session(other).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("Sequestrado", "OUTFIELD")))
                .andExpect(status().isNotFound());
        mvc.perform(post(MEMBERS_OF_GROUP_TWO + "/" + id + "/status").session(other).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"DEACTIVATE\"}"))
                .andExpect(status().isNotFound());

        mvc.perform(get(MEMBERS + "/" + id).session(login("gestor@it.test")))
                .andExpect(jsonPath("$.fullName").value("Joao Silva"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void writeWithoutCsrfTokenIsRejectedEvenForTheManager() throws Exception {
        mvc.perform(post(MEMBERS).session(login("gestor@it.test"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("Sem Token", "OUTFIELD")))
                .andExpect(status().isForbidden());

        assertThat(countMembers(GROUP_ONE)).isZero();
    }

    @Test
    void withoutLoginTheMembersAreaIs401() throws Exception {
        mvc.perform(get(MEMBERS)).andExpect(status().isUnauthorized());
        mvc.perform(post(MEMBERS).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("Anonimo", "OUTFIELD")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateChangesTheDetailsAndKeepsTheSameMember() throws Exception {
        MockHttpSession manager = login("gestor@it.test");
        String id = register(manager, "Joao Silva");

        mvc.perform(put(MEMBERS + "/" + id).session(manager).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("Joao Souza", "GOALKEEPER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.fullName").value("Joao Souza"))
                .andExpect(jsonPath("$.phone").value("98991234567"))
                .andExpect(jsonPath("$.position").value("GOALKEEPER"))
                .andExpect(jsonPath("$.joinedOn").value("2005-03-12"))
                .andExpect(jsonPath("$.notes").value("Capitao"));

        mvc.perform(get(MEMBERS + "/" + id).session(manager))
                .andExpect(jsonPath("$.fullName").value("Joao Souza"));
        assertThat(countMembers(GROUP_ONE)).isEqualTo(1);
    }

    @Test
    void leaveCycleWorksAndAnInvalidTransitionIs422() throws Exception {
        MockHttpSession manager = login("gestor@it.test");
        String id = register(manager, "Joao Silva");

        mvc.perform(post(MEMBERS + "/" + id + "/status").session(manager).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"PUT_ON_LEAVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ON_LEAVE"));
        mvc.perform(post(MEMBERS + "/" + id + "/status").session(manager).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"RETURN_FROM_LEAVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(post(MEMBERS + "/" + id + "/status").session(manager).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"RETURN_FROM_LEAVE\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_MEMBER_STATUS_TRANSITION"));

        mvc.perform(get(MEMBERS + "/" + id).session(manager))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void listIsSortedByNameAndFiltersByStatus() throws Exception {
        MockHttpSession manager = login("gestor@it.test");
        String zeca = register(manager, "Zeca");
        register(manager, "Ana");
        changeStatus(manager, zeca, "DEACTIVATE");

        mvc.perform(get(MEMBERS).session(manager))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].fullName").value("Ana"))
                .andExpect(jsonPath("$[1].fullName").value("Zeca"));
        mvc.perform(get(MEMBERS + "?status=INACTIVE").session(manager))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Zeca"));
        mvc.perform(get(MEMBERS + "?status=ACTIVE").session(manager))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Ana"));
    }

    @Test
    void invalidInputIs400AndNothingIsCreated() throws Exception {
        MockHttpSession manager = login("gestor@it.test");

        mvc.perform(post(MEMBERS).session(manager).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"  \",\"position\":\"OUTFIELD\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mvc.perform(post(MEMBERS).session(manager).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("Joao", "ATACANTE")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(MEMBERS).session(manager).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Joao\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(MEMBERS + "/nao-e-um-uuid").session(manager)).andExpect(status().isBadRequest());
        mvc.perform(get(MEMBERS + "?status=QUALQUER").session(manager)).andExpect(status().isBadRequest());

        assertThat(countMembers(GROUP_ONE)).isZero();
    }

    @Test
    void invalidPhoneIs422AndNothingIsCreated() throws Exception {
        mvc.perform(post(MEMBERS).session(login("gestor@it.test")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Joao\",\"phone\":\"123\",\"position\":\"OUTFIELD\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_MEMBER_DATA"));

        assertThat(countMembers(GROUP_ONE)).isZero();
    }

    // ---------- regras do banco ----------

    @Test
    void sameLoginCannotBeLinkedTwiceInTheSameGroupButCanBeInAnother() {
        UUID account = userIdOf("comum@it.test");
        insertMemberRow(UUID.randomUUID(), GROUP_ONE, account, "98991234567");

        assertThatThrownBy(() -> insertMemberRow(UUID.randomUUID(), GROUP_ONE, account, "98991234567"))
                .isInstanceOf(DataIntegrityViolationException.class);

        insertMemberRow(UUID.randomUUID(), GROUP_TWO, account, "98991234567");
        assertThat(countMembers(GROUP_TWO)).isEqualTo(1);
    }

    @Test
    void databaseRejectsMalformedPhone() {
        assertThatThrownBy(() -> insertMemberRow(UUID.randomUUID(), GROUP_ONE, userIdOf("comum@it.test"), "abc"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deletingTheLoginAccountKeepsTheMemberWithoutLogin() {
        UserAccount lonely = saveUserPort.save(UserAccount.invite(UserId.newId(), new Email("sozinho@it.test"), "Sozinho")
                .activate(passwordHasherPort.hash(PASSWORD)));
        UUID memberId = UUID.randomUUID();
        insertMemberRow(memberId, GROUP_ONE, userIdOf("sozinho@it.test"), "98991234567");

        jdbc.update("DELETE FROM app_user WHERE email = 'sozinho@it.test'");

        assertThat(lonely).isNotNull();
        assertThat(countMembers(GROUP_ONE)).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "SELECT linked_user_id IS NULL FROM member WHERE id = ?", Boolean.class, memberId)).isTrue();
    }
}
