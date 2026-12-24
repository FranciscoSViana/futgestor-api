package com.futgestorapi.identity.adapter.out.notification;

import com.futgestorapi.identity.application.port.out.RecoveryDeliveryPort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.RecoveryChannel;
import com.futgestorapi.identity.domain.model.UserId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Entrega por e-mail (SMTP). Só existe com o perfil "email" ligado (SPRING_PROFILES_ACTIVE=prod,email) e as variáveis
 * SPRING_MAIL_HOST, SPRING_MAIL_PORT, SPRING_MAIL_USERNAME, SPRING_MAIL_PASSWORD e FUTGESTOR_MAIL_FROM, vindas do
 * Secret Manager; nada disso é gravado em arquivo. Funciona com SES, SendGrid, Mailgun ou qualquer SMTP.
 */
@Component
@Profile("email")
class SmtpRecoveryDeliveryAdapter implements RecoveryDeliveryPort {

    private final JavaMailSender mailSender;
    private final String from;

    SmtpRecoveryDeliveryAdapter(JavaMailSender mailSender, @Value("${FUTGESTOR_MAIL_FROM}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public RecoveryChannel channel() {
        return RecoveryChannel.EMAIL;
    }

    @Override
    public void deliver(UserId userId, Email email, String fullName, String link, Instant expiresAt) {
        long minutes = Math.max(1, Duration.between(Instant.now(), expiresAt).toMinutes());
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email.value());
        message.setSubject("FutGestor: redefinição de senha");
        message.setText("""
                Olá, %s.

                Recebemos um pedido para redefinir a senha da sua conta no FutGestor.
                Use o link abaixo (vale por cerca de %d minutos e só pode ser usado uma vez):

                %s

                Se não foi você, ignore este e-mail: sua senha continua a mesma.
                """.formatted(fullName, minutes, link));
        mailSender.send(message);
    }
}
