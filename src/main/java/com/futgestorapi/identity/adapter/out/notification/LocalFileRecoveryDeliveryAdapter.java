package com.futgestorapi.identity.adapter.out.notification;

import com.futgestorapi.identity.application.port.out.RecoveryDeliveryPort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.RecoveryChannel;
import com.futgestorapi.identity.domain.model.UserId;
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
 * SÓ PARA DESENVOLVIMENTO (perfil dev, sem o perfil email): em vez de mandar e-mail, anota o link no arquivo local
 * dev-outbox/recovery-links.txt (fora do Git). O link não vai para o log.
 */
@Component
@Profile("dev & !email")
class LocalFileRecoveryDeliveryAdapter implements RecoveryDeliveryPort {

    private static final Logger LOG = LoggerFactory.getLogger(LocalFileRecoveryDeliveryAdapter.class);
    private static final Path FILE = Path.of("dev-outbox", "recovery-links.txt");

    @Override
    public RecoveryChannel channel() {
        return RecoveryChannel.EMAIL;
    }

    @Override
    public void deliver(UserId userId, Email email, String fullName, String link, Instant expiresAt) {
        String line = Instant.now() + " | " + email.value() + " | " + link + " | vale até " + expiresAt + System.lineSeparator();
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException exception) {
            throw new UncheckedIOException("Não foi possível gravar o link de desenvolvimento", exception);
        }
        LOG.info("Link de recuperação gravado em {} (somente desenvolvimento)", FILE);
    }
}
