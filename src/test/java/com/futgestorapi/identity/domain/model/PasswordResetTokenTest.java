package com.futgestorapi.identity.domain.model;

import com.futgestorapi.identity.domain.exception.PasswordResetLinkInvalidException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PasswordResetTokenTest {

    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");

    private PasswordResetToken issue() {
        return PasswordResetToken.issue(UUID.randomUUID(), UserId.newId(), "a".repeat(64),
                RecoveryChannel.EMAIL, null, NOW, Duration.ofMinutes(30));
    }

    @Test
    void isUsableUntilTheExactExpiryInstant() {
        PasswordResetToken token = issue();

        assertThat(token.isUsableAt(NOW.plus(Duration.ofMinutes(30)).minusMillis(1))).isTrue();
        assertThat(token.isUsableAt(NOW.plus(Duration.ofMinutes(30)))).isFalse();
    }

    @Test
    void consumingMarksItUsedAndASecondUseFails() {
        PasswordResetToken consumed = issue().consume(NOW.plusSeconds(5));

        assertThat(consumed.usedAt()).isEqualTo(NOW.plusSeconds(5));
        assertThatThrownBy(() -> consumed.consume(NOW.plusSeconds(6)))
                .isInstanceOf(PasswordResetLinkInvalidException.class);
    }

    @Test
    void anExpiredTokenCannotBeConsumed() {
        assertThatThrownBy(() -> issue().consume(NOW.plus(Duration.ofHours(1))))
                .isInstanceOf(PasswordResetLinkInvalidException.class);
    }

    @Test
    void validityMustBePositive() {
        assertThatThrownBy(() -> PasswordResetToken.issue(UUID.randomUUID(), UserId.newId(), "a".repeat(64),
                RecoveryChannel.EMAIL, null, NOW, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void toStringNeverShowsTheHash() {
        assertThat(issue().toString()).doesNotContain("a".repeat(64));
    }
}
