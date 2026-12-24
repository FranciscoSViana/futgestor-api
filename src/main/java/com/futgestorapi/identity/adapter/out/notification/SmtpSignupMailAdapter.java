package com.futgestorapi.identity.adapter.out.notification;

import com.futgestorapi.identity.application.port.out.SignupMailPort;
import com.futgestorapi.identity.domain.model.Email;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.io.UnsupportedEncodingException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * E-mails do cadastro por SMTP (Brevo ou qualquer outro), em HTML + texto, a partir dos modelos de resources/mail.
 * Só existe com o perfil "email" (mesmas variáveis do e-mail de recuperação de senha).
 */
@Component
@Profile("email")
class SmtpSignupMailAdapter implements SignupMailPort {

    private final JavaMailSender mailSender;
    private final String from;
    private final String fromName;
    private final MailTemplateRenderer renderer = new MailTemplateRenderer();

    SmtpSignupMailAdapter(
            JavaMailSender mailSender,
            @Value("${FUTGESTOR_MAIL_FROM}") String from,
            @Value("${futgestor.mail.from-name:FutGestor}") String fromName) {
        this.mailSender = mailSender;
        this.from = from;
        this.fromName = fromName;
    }

    @Override
    public void sendConfirmation(Email to, String fullName, String link, Instant expiresAt) {
        long hours = Math.max(1, Duration.between(Instant.now(), expiresAt).toHours());
        send(to, "Confirme seu cadastro no FutGestor", "signup-confirm",
                Map.of("name", firstName(fullName), "link", link, "hours", Long.toString(hours)));
    }

    @Override
    public void sendWelcome(Email to, String fullName, String groupName, String loginLink) {
        send(to, "Bem-vindo ao FutGestor", "signup-welcome",
                Map.of("name", firstName(fullName), "group", groupName, "link", loginLink));
    }

    @Override
    public void sendAlreadyRegistered(Email to, String fullName, String loginLink) {
        send(to, "Você já tem conta no FutGestor", "signup-already-registered",
                Map.of("name", firstName(fullName), "link", loginLink));
    }

    private void send(Email to, String subject, String template, Map<String, String> values) {
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from, fromName);
            helper.setTo(to.value());
            helper.setSubject(subject);
            helper.setText(renderer.text(template, values), renderer.html(template, subject, values));
        } catch (MessagingException | UnsupportedEncodingException exception) {
            throw new IllegalStateException("Não foi possível montar o e-mail", exception);
        }
        mailSender.send(message);
    }

    static String firstName(String fullName) {
        String trimmed = fullName == null ? "" : fullName.strip();
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : (trimmed.isEmpty() ? "tudo bem" : trimmed);
    }
}
