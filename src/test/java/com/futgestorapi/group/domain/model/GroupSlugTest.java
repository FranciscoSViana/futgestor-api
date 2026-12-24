package com.futgestorapi.group.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GroupSlugTest {

    @Test
    void removesAccentsAndSeparatesWithHyphens() {
        assertThat(GroupSlug.from("Pelada dos Amigões — Terça!")).isEqualTo("pelada-dos-amigoes-terca");
    }

    @Test
    void emptyOrSymbolOnlyNameFallsBack() {
        assertThat(GroupSlug.from("***")).isEqualTo("grupo");
        assertThat(GroupSlug.from("   ")).isEqualTo("grupo");
        assertThat(GroupSlug.from(null)).isEqualTo("grupo");
    }

    @Test
    void reservedWordsGetASuffix() {
        assertThat(GroupSlug.from("Admin")).isEqualTo("admin-grupo");
        assertThat(GroupSlug.from("Cadastro")).isEqualTo("cadastro-grupo");
    }

    @Test
    void longNamesAreCutWithoutTrailingHyphen() {
        String slug = GroupSlug.from("a".repeat(49) + " bbbbbbbbbb");
        assertThat(slug.length()).isLessThanOrEqualTo(GroupSlug.MAX_BASE_LENGTH);
        assertThat(slug).doesNotEndWith("-").matches("^[a-z0-9]+(-[a-z0-9]+)*$");
    }
}
