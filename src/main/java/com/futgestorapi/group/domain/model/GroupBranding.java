package com.futgestorapi.group.domain.model;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Identidade visual do grupo: logotipo opcional e três cores no formato #RRGGBB.
 */
public record GroupBranding(String logoUrl, String primaryColor, String secondaryColor, String accentColor) {

    private static final Pattern HEX_COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    public GroupBranding {
        logoUrl = (logoUrl == null || logoUrl.isBlank()) ? null : logoUrl.strip();
        requireColor(primaryColor, "primaryColor");
        requireColor(secondaryColor, "secondaryColor");
        requireColor(accentColor, "accentColor");
    }

    private static void requireColor(String color, String field) {
        Objects.requireNonNull(color, field + " must not be null");
        if (!HEX_COLOR.matcher(color).matches()) {
            throw new IllegalArgumentException(field + " must be in the #RRGGBB format");
        }
    }
}
