package com.futgestorapi.member.domain.model;

import com.futgestorapi.member.domain.exception.InvalidMemberDataException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PhoneNumberTest {

    @Test
    void keepsOnlyDigits() {
        assertThat(new PhoneNumber("(98) 99123-4567").digits()).isEqualTo("98991234567");
    }

    @Test
    void dropsCountryCode() {
        assertThat(new PhoneNumber("+55 98 99123-4567").digits()).isEqualTo("98991234567");
    }

    @Test
    void areaCode55WithoutCountryCodeIsKept() {
        assertThat(new PhoneNumber("55 99123-4567").digits()).isEqualTo("55991234567");
    }

    @Test
    void acceptsLandlineWithTenDigits() {
        assertThat(new PhoneNumber("(98) 3222-1111").digits()).isEqualTo("9832221111");
    }

    @Test
    void internationalAddsCountryCode() {
        assertThat(new PhoneNumber("98991234567").international()).isEqualTo("5598991234567");
    }

    @Test
    void rejectsTooShortAndTooLong() {
        assertThatThrownBy(() -> new PhoneNumber("99123-4567")).isInstanceOf(InvalidMemberDataException.class);
        assertThatThrownBy(() -> new PhoneNumber("123456789012345")).isInstanceOf(InvalidMemberDataException.class);
    }

    @Test
    void rejectsNull() {
        assertThatThrownBy(() -> new PhoneNumber(null)).isInstanceOf(InvalidMemberDataException.class);
    }

    @Test
    void toStringDoesNotLeakTheFullNumber() {
        assertThat(new PhoneNumber("98991234567").toString()).doesNotContain("9899123").contains("4567");
    }

    @Test
    void optionalReturnsNullForBlankOrNull() {
        assertThat(PhoneNumber.optional(null)).isNull();
        assertThat(PhoneNumber.optional("   ")).isNull();
    }

    @Test
    void optionalParsesWhenPresent() {
        assertThat(PhoneNumber.optional("(98) 99123-4567").digits()).isEqualTo("98991234567");
    }
}
