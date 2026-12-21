package com.futgestorapi.integration;

import com.futgestorapi.identity.application.port.out.PasswordHasherPort;
import com.futgestorapi.identity.application.port.out.SaveUserPort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.domain.model.UserId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class SecurityHardeningIntegrationTest {

    private static final String PASSWORD = "senha-segura-123";
    private static final List<String> ALLOWED_PREFIXES = List.of("/api/v1/public/", "/api/v1/auth/", "/api/v1/g/", "/api/v1/internal/", "/error");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SaveUserPort saveUserPort;

    @Autowired
    private PasswordHasherPort passwordHasherPort;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        cleanUp();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
        for (String email : List.of("bloqueio@it.test", "reinicia@it.test", "livre@it.test")) {
            saveUserPort.save(UserAccount.invite(UserId.newId(), new Email(email), "Pessoa")
                    .activate(passwordHasherPort.hash(PASSWORD)));
        }
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM app_user WHERE email LIKE '%@it.test'");
    }

    private void login(String email, String password, int expectedStatus) throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void fiveWrongPasswordsLockTheAccountEvenAgainstTheCorrectPassword() throws Exception {
        for (int i = 0; i < 5; i++) {
            login("bloqueio@it.test", "senha-errada-999", 401);
        }

        login("bloqueio@it.test", PASSWORD, 401);
        login("livre@it.test", PASSWORD, 200);
    }

    @Test
    void successfulLoginResetsTheFailureCounter() throws Exception {
        for (int i = 0; i < 4; i++) {
            login("reinicia@it.test", "senha-errada-999", 401);
        }
        login("reinicia@it.test", PASSWORD, 200);

        for (int i = 0; i < 4; i++) {
            login("reinicia@it.test", "senha-errada-999", 401);
        }
        login("reinicia@it.test", PASSWORD, 200);
    }

    @Test
    void responsesCarrySecurityHeaders() throws Exception {
        mvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    /**
     * Trava de convenção: toda a rota nova precisa de nascer numa área pública, de autenticação, por grupo ou
     * interna (autenticada por segredo, usada só pelo agendador).
     */
    @Test
    void everyEndpointLivesInAnAreaThatTheSecurityRulesKnow() {
        List<String> strays = handlerMapping.getHandlerMethods().keySet().stream()
                .flatMap(info -> info.getPathPatternsCondition().getPatternValues().stream())
                .filter(pattern -> ALLOWED_PREFIXES.stream().noneMatch(pattern::startsWith))
                .toList();

        assertThat(strays).as("endpoints fora das áreas públicas, de autenticação, por grupo ou internas").isEmpty();
    }
}
