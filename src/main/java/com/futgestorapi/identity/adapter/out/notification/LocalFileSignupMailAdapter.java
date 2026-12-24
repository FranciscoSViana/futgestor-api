package com.futgestorapi.identity.adapter.out.notification;

import com.futgestorapi.identity.application.port.out.SignupMailPort;
import com.futgestorapi.identity.domain.model.Email;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

/**
 * SÓ PARA DESENVOLVIMENTO (perfil dev, sem o perfil email): em vez de mandar e-mail, anota no arquivo local
 * dev-outbox/signup-mails.txt (fora do Git) o que seria enviado, com o link de confirmação. O link não vai para o log.
 */
@Component
@Profile("dev & !email")
class LocalFileSignupMailAdapter implements SignupMailPort {

    private static final Logger LOG = LoggerFactory.getLogger(LocalFileSignupMailAdapter.class);
    private static final Path FILE = Path.of("dev-outbox", "signup-mails.txt");

    @Override
    public void sendConfirmation(Email to, String fullName, String link, Instant expiresAt) {
        append("CONFIRMACAO", to, link + " | vale até " + expiresAt);
    }

    @Override
    public void sendWelcome(Email to, String fullName, String groupName, String loginLink) {
        append("BOAS-VINDAS", to, groupName + " | " + loginLink);
    }

    @Override
    public void sendAlreadyRegistered(Email to, String fullName, String loginLink) {
        append("JA-TEM-CONTA", to, loginLink);
    }

    private void append(String kind, Email to, String detail) {
        String line = Instant.now() + " | " + kind + " | " + to.value() + " | " + detail + System.lineSeparator();
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException exception) {
            throw new UncheckedIOException("Não foi possível gravar o e-mail de desenvolvimento", exception);
        }
        LOG.info("E-mail de cadastro ({}) gravado em {} (somente desenvolvimento)", kind, FILE);
    }
}
