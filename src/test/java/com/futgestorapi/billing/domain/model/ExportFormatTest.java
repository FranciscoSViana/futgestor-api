package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExportFormatTest {

    @Test
    void parsesCsvAndPdfIgnoringCaseAndSpaces() {
        assertThat(ExportFormat.parse("csv")).isEqualTo(ExportFormat.CSV);
        assertThat(ExportFormat.parse(" PDF ")).isEqualTo(ExportFormat.PDF);
    }

    @Test
    void unknownOrMissingFormatIsABusinessRuleError() {
        assertThatThrownBy(() -> ExportFormat.parse("xml"))
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.code()).isEqualTo("EXPORT_FORMAT_INVALID"));
        assertThatThrownBy(() -> ExportFormat.parse(null)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void contentTypesAreTheDownloadTypes() {
        assertThat(ExportFormat.CSV.contentType()).isEqualTo("text/csv;charset=UTF-8");
        assertThat(ExportFormat.PDF.contentType()).isEqualTo("application/pdf");
    }
}
