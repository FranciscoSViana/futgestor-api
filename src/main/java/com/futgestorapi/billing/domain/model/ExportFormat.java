package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

/**
 * Formatos de exportação aceitos no parâmetro {@code format}.
 */
public enum ExportFormat {

    CSV("csv", "text/csv;charset=UTF-8"),
    PDF("pdf", "application/pdf");

    private final String parameter;
    private final String contentType;

    ExportFormat(String parameter, String contentType) {
        this.parameter = parameter;
        this.contentType = contentType;
    }

    public String contentType() {
        return contentType;
    }

    public static ExportFormat parse(String raw) {
        if (raw != null) {
            for (ExportFormat format : values()) {
                if (format.parameter.equalsIgnoreCase(raw.trim())) {
                    return format;
                }
            }
        }
        throw new BusinessRuleException("EXPORT_FORMAT_INVALID", "Formato de exportação inválido. Use csv ou pdf.");
    }
}
