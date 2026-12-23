package com.futgestorapi.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.core.userdetails.User;
import org.springframework.session.Session; // NOVO
import org.springframework.session.SessionRepository; // NOVO
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sessão compartilhada no PostgreSQL: o esquema existe (V17) e o contexto de segurança de verdade
 * (SecurityContext com o usuário do Spring Security) sobrevive a gravar e ler do banco.
 */
@SpringBootTest
@ActiveProfiles("test")
@SuppressWarnings("unchecked") // NOVO
class SpringSessionJdbcIntegrationTest {

    @SuppressWarnings("rawtypes") // NOVO: o tipo genérico do repositório usa uma classe interna inacessível
    @Autowired
    private SessionRepository sessions; // NOVO
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void sessionTablesExistFromTheMigration() {
        Integer tables = jdbc.queryForObject("""
                SELECT count(*) FROM information_schema.tables
                WHERE table_schema = 'public' AND table_name IN ('spring_session', 'spring_session_attributes')
                """, Integer.class);
        assertThat(tables).isEqualTo(2);
    }

    @Test
    void securityContextSurvivesTheRoundTripThroughTheDatabase() {
        assertThat(sessions).isInstanceOf(JdbcIndexedSessionRepository.class); // NOVO: é o repositório JDBC
        Session session = sessions.createSession(); // NOVO
        SecurityContext context = new SecurityContextImpl(UsernamePasswordAuthenticationToken.authenticated(
                User.withUsername("sessao@it.test").password("{noop}x").authorities(AuthorityUtils.NO_AUTHORITIES).build(),
                null,
                AuthorityUtils.NO_AUTHORITIES));
        session.setAttribute("SPRING_SECURITY_CONTEXT", context);
        sessions.save(session); // NOVO
        String id = session.getId(); // NOVO

        try {
            Session loaded = sessions.findById(id); // NOVO
            assertThat(loaded).isNotNull();
            SecurityContext restored = loaded.getAttribute("SPRING_SECURITY_CONTEXT");
            assertThat(restored.getAuthentication().getName()).isEqualTo("sessao@it.test");
            assertThat(restored.getAuthentication().isAuthenticated()).isTrue();
        } finally {
            sessions.deleteById(id); // NOVO
        }
        assertThat(sessions.findById(id)).isNull(); // NOVO
    }
}
