package com.futgestorapi.billing.domain.model;

import com.futgestorapi.shared.domain.model.MemberName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OpeningBalanceCsvTemplateTest {

    private final UUID idA = UUID.randomUUID();
    private final UUID idB = UUID.randomUUID();

    @Test
    void rendersHeaderAndOneBlankRowPerMemberWithWindowsLineEndings() {
        String csv = OpeningBalanceCsvTemplate.render(
                List.of(new MemberName(idA, "Ana Souza"), new MemberName(idB, "Bruno Lima")));

        assertThat(csv).isEqualTo("id;nome;tipo;valor;observacao\r\n"
                + idA + ";Ana Souza;;;\r\n"
                + idB + ";Bruno Lima;;;\r\n");
    }

    @Test
    void noMembersMeansOnlyTheHeader() {
        assertThat(OpeningBalanceCsvTemplate.render(List.of())).isEqualTo("id;nome;tipo;valor;observacao\r\n");
    }

    @Test
    void namesWithSeparatorsOrQuotesAreQuoted() {
        String csv = OpeningBalanceCsvTemplate.render(List.of(new MemberName(idA, "Silva; \"Juninho\" Jr")));

        assertThat(csv).contains(idA + ";\"Silva; \"\"Juninho\"\" Jr\";;;");
    }

    @Test
    void namesThatLookLikeFormulasAreNeutralized() {
        String csv = OpeningBalanceCsvTemplate.render(List.of(
                new MemberName(idA, "=SOMA(A1:A9)"), new MemberName(idB, "@alguem")));

        assertThat(csv).contains(idA + ";'=SOMA(A1:A9);;;").contains(idB + ";'@alguem;;;");
    }

    @Test
    void theTemplateIsReadBackByTheImportParserWithoutErrorsAndWithEveryRowSkipped() {
        String csv = OpeningBalanceCsvTemplate.render(List.of(
                new MemberName(idA, "Ana Souza"), new MemberName(idB, "Silva; \"Juninho\" Jr")));

        OpeningBalanceCsvContent content = OpeningBalanceCsvParser.parse(csv);

        assertThat(content.errors()).isEmpty();
        assertThat(content.rows()).isEmpty();
        assertThat(content.skipped()).isEqualTo(2);
    }

    @Test
    void aFilledTemplateRowIsReadAsABalance() {
        String csv = OpeningBalanceCsvTemplate.render(List.of(new MemberName(idA, "Ana Souza")))
                .replace(idA + ";Ana Souza;;;", idA + ";Ana Souza;DIVIDA;150,50;");

        OpeningBalanceCsvContent content = OpeningBalanceCsvParser.parse(csv);

        assertThat(content.errors()).isEmpty();
        assertThat(content.rows()).singleElement().satisfies(row -> {
            assertThat(row.memberId()).isEqualTo(idA);
            assertThat(row.type()).isEqualTo(OpeningBalanceType.DEBT);
            assertThat(row.amount()).isEqualByComparingTo("150.50");
        });
    }
}
