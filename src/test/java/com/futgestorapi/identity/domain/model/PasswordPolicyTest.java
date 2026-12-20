package com.futgestorapi.identity.domain.model;

import com.futgestorapi.identity.domain.exception.WeakPasswordException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordPolicyTest {

    @Test
    void acceptsAPasswordWithTenCharacters() {
        assertThatCode(() -> PasswordPolicy.validate("abcdefghij")).doesNotThrowAnyException();
    }

    @Test
    void rejectsPasswordsShorterThanTenCharacters() {
        assertThatThrownBy(() -> PasswordPolicy.validate("abcdefghi")).isInstanceOf(WeakPasswordException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate(null)).isInstanceOf(WeakPasswordException.class);
    }

    @Test
    void rejectsBlankPasswords() {
        assertThatThrownBy(() -> PasswordPolicy.validate("            ")).isInstanceOf(WeakPasswordException.class);
    }

    @Test
    void acceptsExactlySeventyTwoBytes() {
        assertThatCode(() -> PasswordPolicy.validate("a".repeat(72))).doesNotThrowAnyException();
    }

    @Test
    void rejectsMoreThanSeventyTwoBytes() {
        assertThatThrownBy(() -> PasswordPolicy.validate("a".repeat(73))).isInstanceOf(WeakPasswordException.class);
    }

    @Test
    void countsBytesNotCharacters() {
        // 40 caracteres "ã" = 80 bytes em UTF-8, acima do limite do BCrypt
        assertThatThrownBy(() -> PasswordPolicy.validate("ã".repeat(40))).isInstanceOf(WeakPasswordException.class);
    }
}
