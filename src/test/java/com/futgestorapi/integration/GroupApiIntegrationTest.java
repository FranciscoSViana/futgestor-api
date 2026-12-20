package com.futgestorapi.integration;

import com.futgestorapi.group.application.port.out.LoadGroupPort;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@SpringBootTest
@ActiveProfiles("test")
class GroupApiIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private LoadGroupPort loadGroupPort;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = webAppContextSetup(context).apply(springSecurity()).build();
        cleanUp();
        insertGroup("it-ativo", "Grupo Ativo", true);
        insertGroup("it-inativo", "Grupo Inativo", false);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM football_group WHERE slug LIKE 'it-%'");
    }

    private void insertGroup(String slug, String name, boolean active) {
        jdbc.update("""
                INSERT INTO football_group (id, slug, name, active, primary_color, secondary_color, accent_color, founded_year)
                VALUES (?, ?, ?, ?, '#1B3FA0', '#D5202A', '#B8BEC6', 2005)
                """, UUID.randomUUID(), slug, name, active);
    }

    @Test
    void persistenceFindsOnlyActiveGroups() {
        assertThat(loadGroupPort.findActiveBySlug("it-ativo")).hasValueSatisfying(group -> {
            assertThat(group.name()).isEqualTo("Grupo Ativo");
            assertThat(group.foundedYear()).isEqualTo(2005);
            assertThat(group.branding().primaryColor()).isEqualTo("#1B3FA0");
        });
        assertThat(loadGroupPort.findActiveBySlug("it-inativo")).isEmpty();
        assertThat(loadGroupPort.findActiveBySlug("it-inexistente")).isEmpty();
    }

    @Test
    void publicBrandingEndpointRequiresNoAuthentication() throws Exception {
        mvc.perform(get("/api/v1/public/groups/it-ativo/branding"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("it-ativo"))
                .andExpect(jsonPath("$.colors.primary").value("#1B3FA0"));
    }

    @Test
    void inactiveOrUnknownGroupsAnswer404() throws Exception {
        mvc.perform(get("/api/v1/public/groups/it-inativo/branding"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GROUP_NOT_FOUND"));
        mvc.perform(get("/api/v1/public/groups/it-inexistente/branding"))
                .andExpect(status().isNotFound());
    }

    @Test
    void anythingOutsidePublicRoutesRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/v1/groups/it-ativo")).andExpect(status().is4xxClientError());
    }

    @Test
    void healthEndpointIsOpen() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
