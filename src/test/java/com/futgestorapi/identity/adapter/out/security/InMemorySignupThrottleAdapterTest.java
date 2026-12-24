package com.futgestorapi.identity.adapter.out.security;

import com.futgestorapi.identity.domain.model.Email;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class InMemorySignupThrottleAdapterTest {

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-24T10:00:00Z");

        void advance(java.time.Duration duration) {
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

    private final MutableClock clock = new MutableClock();
    private final InMemorySignupThrottleAdapter adapter = new InMemorySignupThrottleAdapter(clock, 2, 1);

    @Test
    void limitsPerIpAndResetsAfterTheWindow() {
        assertThat(adapter.tryAcquireIp("ip-a")).isTrue();
        assertThat(adapter.tryAcquireIp("ip-a")).isTrue();
        assertThat(adapter.tryAcquireIp("ip-a")).isFalse();
        assertThat(adapter.tryAcquireIp("ip-b")).isTrue();

        clock.advance(InMemorySignupThrottleAdapter.WINDOW);

        assertThat(adapter.tryAcquireIp("ip-a")).isTrue();
    }

    @Test
    void limitsPerEmailIndependentlyOfIp() {
        Email ana = new Email("ana@teste.com");
        Email bia = new Email("bia@teste.com");

        assertThat(adapter.tryAcquireEmail(ana)).isTrue();
        assertThat(adapter.tryAcquireEmail(ana)).isFalse();
        assertThat(adapter.tryAcquireEmail(bia)).isTrue();
    }
}
