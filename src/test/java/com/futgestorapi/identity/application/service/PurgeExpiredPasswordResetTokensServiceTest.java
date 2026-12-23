package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.out.PurgePasswordResetTokensPort;
import com.futgestorapi.identity.support.TestClock;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PurgeExpiredPasswordResetTokensServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");

    @Test
    void deletesOnlyWhatExpiredBeforeTheRetentionWindow() {
        AtomicReference<Instant> receivedCutoff = new AtomicReference<>();
        PurgePasswordResetTokensPort port = cutoff -> {
            receivedCutoff.set(cutoff);
            return 4;
        };
        var service = new PurgeExpiredPasswordResetTokensService(port, new TestClock(NOW), Duration.ofDays(7));

        int deleted = service.execute();

        assertThat(deleted).isEqualTo(4);
        assertThat(receivedCutoff.get()).isEqualTo(Instant.parse("2026-12-16T12:00:00Z"));
    }

    @Test
    void zeroRetentionUsesNowAsCutoff() {
        AtomicReference<Instant> receivedCutoff = new AtomicReference<>();
        PurgePasswordResetTokensPort port = cutoff -> {
            receivedCutoff.set(cutoff);
            return 0;
        };

        new PurgeExpiredPasswordResetTokensService(port, new TestClock(NOW), Duration.ZERO).execute();

        assertThat(receivedCutoff.get()).isEqualTo(NOW);
    }

    @Test
    void negativeRetentionIsRejected() {
        assertThatThrownBy(() -> new PurgeExpiredPasswordResetTokensService(
                cutoff -> 0, new TestClock(NOW), Duration.ofDays(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
