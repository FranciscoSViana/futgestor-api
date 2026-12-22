package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Modelos de mensagem de cobrança. Campos entre chaves, como {total}. A mensagem do grupo nunca cita nomes.
 */
public final class MessageTemplates {

    public static final int MAX_LENGTH = 1000;
    public static final String DEFAULT_GROUP =
            "Pessoal, lembrete: temos {quantidade} cobrança(s) em aberto, somando {total}. "
                    + "Quem ainda não acertou, por favor regularize. Obrigado!";
    public static final String DEFAULT_INDIVIDUAL =
            "Olá, {nome}! Passando para lembrar da sua cobrança de {valor}, com vencimento em {vencimento}. "
                    + "Qualquer dúvida, é só chamar.";

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^{}]*)}");
    private static final Set<String> GROUP_FIELDS = Set.of("total", "quantidade");
    private static final Set<String> INDIVIDUAL_FIELDS = Set.of("nome", "valor", "vencimento", "quantidade");

    private MessageTemplates() {
    }

    /**
     * Texto em branco vira {@code null} (usa o modelo padrão).
     */
    public static String normalizeGroup(String raw) {
        if (raw != null && raw.contains("{nome}")) {
            throw new BusinessRuleException("NOTIFICATION_GROUP_TEMPLATE_NAMES",
                    "A mensagem do grupo não pode citar nomes.");
        }
        return normalize(raw, GROUP_FIELDS);
    }

    public static String normalizeIndividual(String raw) {
        return normalize(raw, INDIVIDUAL_FIELDS);
    }

    public static String render(String template, Map<String, String> values) {
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(out, Matcher.quoteReplacement(values.getOrDefault(matcher.group(1), matcher.group())));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private static String normalize(String raw, Set<String> allowed) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String text = raw.strip();
        if (text.length() > MAX_LENGTH) {
            throw new BusinessRuleException("NOTIFICATION_TEMPLATE_TOO_LONG",
                    "O modelo aceita no máximo " + MAX_LENGTH + " caracteres.");
        }
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            if (!allowed.contains(matcher.group(1))) {
                throw new BusinessRuleException("NOTIFICATION_TEMPLATE_INVALID",
                        "Campo desconhecido no modelo: {" + matcher.group(1) + "}. Campos aceitos: "
                                + String.join(", ", allowed.stream().sorted().map(field -> "{" + field + "}").toList()));
            }
        }
        return text;
    }
}
