package com.futgestorapi.identity.adapter.out.security;

import com.futgestorapi.identity.domain.model.Email;
import org.junit.jupiter.api.Test;

import java.time.*;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryLoginThrottleAdapterTest {

    private static final class MutableClock extends Clock {
        private Instant now;

        private MutableClock(Instant now) {
            this.now = now;
        }

        private void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-19T12:00:00Z"));
    private final InMemoryLoginThrottleAdapter adapter = new InMemoryLoginThrottleAdapter(clock);
    private final Email ana = new Email("ana@it.test");
    private final Email beto = new Email("beto@it.test");

    private void fail(Email email, int times) {
        for (int i = 0; i < times; i++) {
            adapter.recordFailure(email);
        }
    }

    @Test
    void fourFailuresDoNotLockButTheFifthDoes() {
        fail(ana, 4);
        assertThat(adapter.isLocked(ana)).isFalse();

        fail(ana, 1);
        assertThat(adapter.isLocked(ana)).isTrue();
    }

    @Test
    void lockEndsExactlyAfterFifteenMinutes() {
        fail(ana, 5);

        clock.advance(Duration.ofMinutes(15).minusSeconds(1));
        assertThat(adapter.isLocked(ana)).isTrue();

        clock.advance(Duration.ofSeconds(1));
        assertThat(adapter.isLocked(ana)).isFalse();
    }

    @Test
    void failuresSpreadOverMoreThanTheWindowDoNotAccumulate() {
        fail(ana, 3);
        clock.advance(Duration.ofMinutes(16));
        fail(ana, 2);

        assertThat(adapter.isLocked(ana)).isFalse();
    }

    @Test
    void successfulLoginResetsTheCounter() {
        fail(ana, 4);
        adapter.reset(ana);
        fail(ana, 4);

        assertThat(adapter.isLocked(ana)).isFalse();
    }

    @Test
    void eachEmailHasItsOwnCounter() {
        fail(ana, 5);

        assertThat(adapter.isLocked(ana)).isTrue();
        assertThat(adapter.isLocked(beto)).isFalse();
    }

    @Test
    void attemptingDuringTheLockDoesNotExtendIt() {
        fail(ana, 5);
        clock.advance(Duration.ofMinutes(10));
        fail(ana, 3);

        clock.advance(Duration.ofMinutes(5));
        assertThat(adapter.isLocked(ana)).isFalse();
    }
}
