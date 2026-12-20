package com.futgestorapi.identity.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailTest {

    @Test
    void normalizesCaseAndSurroundingSpaces() {
        assertThat(new Email("  Francisco@Exemplo.COM ").value()).isEqualTo("francisco@exemplo.com");
    }

    @Test
    void rejectsInvalidFormats() {
        assertThatThrownBy(() -> new Email("sem-arroba")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Email("a@b")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Email("a b@c.com")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsAddressesLongerThan254Characters() {
        String longLocal = "a".repeat(250);
        assertThatThrownBy(() -> new Email(longLocal + "@x.com")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void sameAddressInDifferentCaseIsEqual() {
        assertThat(new Email("A@B.com")).isEqualTo(new Email("a@b.COM"));
    }
}
