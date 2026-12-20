package com.futgestorapi.group.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Grupo de futebol (tenant).
 */
public record FootballGroup(
        GroupId id,
        String slug,
        String name,
        boolean active,
        Integer foundedYear,
        GroupBranding branding) {

    private static final Pattern SLUG = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");

    public FootballGroup {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(slug, "slug must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(branding, "branding must not be null");
        if (!SLUG.matcher(slug).matches()) {
            throw new IllegalArgumentException("Invalid group slug: " + slug);
        }
        if (name.isBlank()) {
            throw new IllegalArgumentException("Group name must not be blank");
        }
    }
}
