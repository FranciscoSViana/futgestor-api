package com.futgestorapi.billing.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExportFileNamesTest {

    @Test
    void removesAccentsAndSymbolsAndFallsBackWhenNothingIsLeft() {
        assertThat(ExportFileNames.slug("José d'Ávila")).isEqualTo("jose-d-avila");
        assertThat(ExportFileNames.slug("  Ana   Souza ")).isEqualTo("ana-souza");
        assertThat(ExportFileNames.slug("???")).isEqualTo("arquivo");
        assertThat(ExportFileNames.slug(null)).isEqualTo("arquivo");
    }
}
