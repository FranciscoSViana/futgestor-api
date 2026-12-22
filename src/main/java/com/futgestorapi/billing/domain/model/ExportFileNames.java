package com.futgestorapi.billing.domain.model;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Nomes de arquivo seguros para ‘download’: sem acento, em minúsculas, só letras, dígitos e hífen.
 */
public final class ExportFileNames {

    private ExportFileNames() {
    }

    public static String slug(String raw) {
        String withoutAccents = Normalizer.normalize(raw == null ? "" : raw, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        String slug = withoutAccents.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return slug.isEmpty() ? "arquivo" : slug;
    }
}
