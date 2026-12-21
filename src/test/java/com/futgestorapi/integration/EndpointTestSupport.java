package com.futgestorapi.integration;

import com.futgestorapi.identity.application.port.out.PasswordHasherPort;
import com.futgestorapi.identity.application.port.out.SaveMembershipPort;
import com.futgestorapi.identity.application.port.out.SaveUserPort;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base dos testes de endpoint dos módulos venue e plan. Cada teste cria o seu próprio grupo (slug e e-mails
 * aleatórios), então os testes não dependem uns dos outros nem de dados fixos.
 */
@SpringBootTest
@ActiveProfiles("test")
abstract class EndpointTestSupport {

    protected static final String PASSWORD = "senha-segura-123";

    /**
     * Grupo de teste: o gestor e o membro comum pertencem-lhe.
     */
    record Tenant(UUID groupId, String slug, String managerEmail, String memberEmail) {
        String path(String suffix) {
            return "/api/v1/g/" + slug + suffix;
        }
    }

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

    protected MockMvc mvc;

    @BeforeEach
    void buildMockMvc() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    protected Tenant newTenant() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        GroupId groupId = new GroupId(UUID.randomUUID());
        String slug = "t-" + suffix;
        jdbc.update("""
                INSERT INTO football_group (id, slug, name, active, primary_color, secondary_color, accent_color)
                VALUES (?, ?, ?, true, '#1B3FA0', '#D5202A', '#B8BEC6')
                """, groupId.value(), slug, "Grupo " + slug);
        String manager = "gestor-" + suffix + "@web.test";
        String member = "comum-" + suffix + "@web.test";
        createUser(manager, "Gestor", groupId, GroupRole.MANAGER);
        createUser(member, "Comum", groupId, GroupRole.MEMBER);

        return new Tenant(groupId.value(), slug, manager, member);
    }

    private void createUser(String email, String name, GroupId group, GroupRole role) {
        UserAccount account = saveUserPort.save(UserAccount.invite(UserId.newId(), new Email(email), name)
                .activate(passwordHasherPort.hash(PASSWORD)));
        saveMembershipPort.save(new GroupMembership(account.id(), group, role, true));
    }

    protected MockHttpSession login(String email) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    protected ResultActions getAs(MockHttpSession session, String url) throws Exception {
        return mvc.perform(get(url).session(session));
    }

    protected ResultActions postJson(MockHttpSession session, String url, String body) throws Exception {
        return mvc.perform(post(url).session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    protected ResultActions putJson(MockHttpSession session, String url, String body) throws Exception {
        return mvc.perform(put(url).session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    /**
     * Cria o recurso (espera 201) e devolve o {@code id} da resposta.
     */
    protected String createdId(MockHttpSession session, String url, String body) throws Exception {
        String json = postJson(session, url, body)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(json, "$.id");
    }
}
