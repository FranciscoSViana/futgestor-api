package com.futgestorapi.identity.adapter.out.security;

import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.support.TestClock;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryRecoveryThrottleAdapterTest {

    private final TestClock clock = new TestClock(Instant.parse("2026-12-23T12:00:00Z"));
    private final InMemoryRecoveryThrottleAdapter adapter = new InMemoryRecoveryThrottleAdapter(clock);
    private final Email ana = new Email("ana@it.test");
    private final Email beto = new Email("beto@it.test");

    @Test
    void allowsThreeRequestsAndRefusesTheFourth() {
        assertThat(adapter.tryAcquire(ana)).isTrue();
        assertThat(adapter.tryAcquire(ana)).isTrue();
        assertThat(adapter.tryAcquire(ana)).isTrue();
        assertThat(adapter.tryAcquire(ana)).isFalse();
    }

    @Test
    void theLimitIsPerEmail() {
        for (int i = 0; i < 3; i++) {
            adapter.tryAcquire(ana);
        }

        assertThat(adapter.tryAcquire(ana)).isFalse();
        assertThat(adapter.tryAcquire(beto)).isTrue();
    }

    @Test
    void theWindowRenewsAfterFifteenMinutes() {
        for (int i = 0; i < 3; i++) {
            adapter.tryAcquire(ana);
        }
        clock.advance(Duration.ofMinutes(14));
        assertThat(adapter.tryAcquire(ana)).isFalse();

        clock.advance(Duration.ofMinutes(1));
        assertThat(adapter.tryAcquire(ana)).isTrue();
    }
}
