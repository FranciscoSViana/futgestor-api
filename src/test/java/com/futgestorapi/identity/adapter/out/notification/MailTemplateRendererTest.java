package com.futgestorapi.identity.adapter.out.notification;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MailTemplateRendererTest {

    private final MailTemplateRenderer renderer = new MailTemplateRenderer();

    @Test
    void confirmationFillsEveryPlaceholderInHtmlAndText() {
        Map<String, String> values = Map.of("name", "Francisco", "link", "https://app.test/cadastro/confirmar?token=abc", "hours", "24");

        String html = renderer.html("signup-confirm", "Confirme", values);
        String text = renderer.text("signup-confirm", values);

        assertThat(html).contains("Francisco", "token=abc", "24 horas").doesNotContain("{{");
        assertThat(text).contains("Francisco", "token=abc", "24 horas").doesNotContain("{{");
    }

    @Test
    void htmlEscapesValuesButTextDoesNot() {
        Map<String, String> values = Map.of("name", "<script>alert(1)</script>", "group", "A & B", "link", "https://app.test/login");

        String html = renderer.html("signup-welcome", "Bem-vindo", values);
        String text = renderer.text("signup-welcome", values);

        assertThat(html).doesNotContain("<script>").contains("&lt;script&gt;", "A &amp; B");
        assertThat(text).contains("A & B");
    }

    @Test
    void alreadyRegisteredTemplatesRender() {
        Map<String, String> values = Map.of("name", "Ana", "link", "https://app.test/login");

        assertThat(renderer.html("signup-already-registered", "Aviso", values)).contains("Ana", "ele já tem conta");
        assertThat(renderer.text("signup-already-registered", values)).contains("Ana", "https://app.test/login");
    }

    @Test
    void missingValueFailsInsteadOfSendingAPlaceholder() {
        assertThatThrownBy(() -> renderer.text("signup-confirm", Map.of("name", "Ana")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void unknownTemplateFails() {
        assertThatThrownBy(() -> renderer.text("nao-existe", Map.of())).isInstanceOf(IllegalStateException.class);
    }
}
