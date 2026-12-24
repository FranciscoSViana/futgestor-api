package com.futgestorapi.identity.adapter.out.notification;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Preenche os modelos de e-mail de resources/mail. Cada modelo tem uma versão em HTML (dentro do layout.html) e uma
 * em texto puro, com marcadores {{nome}}. No HTML todo valor é escapado; no texto vai como está. Marcador sem valor
 * é erro (melhor falhar no teste do que mandar "{{link}}" para o cliente).
 */
final class MailTemplateRenderer {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{([a-zA-Z]+)}}");

    String html(String template, String title, Map<String, String> values) {
        String body = fill(load("mail/" + template + ".html"), values, true);
        String layout = load("mail/layout.html");
        return layout.replace("{{title}}", escape(title)).replace("{{body}}", body);
    }

    String text(String template, Map<String, String> values) {
        return fill(load("mail/" + template + ".txt"), values, false);
    }

    private static String fill(String template, Map<String, String> values, boolean escapeValues) {
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String value = values.get(matcher.group(1));
            if (value == null) {
                throw new IllegalStateException("Marcador sem valor no modelo de e-mail: " + matcher.group(1));
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(escapeValues ? escape(value) : value));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String load(String path) {
        try (InputStream stream = MailTemplateRenderer.class.getClassLoader().getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Modelo de e-mail não encontrado: " + path);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
