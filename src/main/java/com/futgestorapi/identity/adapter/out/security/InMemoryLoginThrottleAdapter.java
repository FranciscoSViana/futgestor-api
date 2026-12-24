package com.futgestorapi.identity.adapter.out.security;

import com.futgestorapi.identity.application.port.out.LoginThrottlePort;
import com.futgestorapi.identity.domain.model.Email;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 5 senhas erradas dentro de 15 minutos travam o e-mail por 15 minutos. Memória limitada: entradas vencidas
 * são descartadas e, no limite, a mais antiga sai, para que e-mails inventados não encham a memória.
 */
@Component
class InMemoryLoginThrottleAdapter implements LoginThrottlePort {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);
    static final Duration LOCK = Duration.ofMinutes(15);
    static final int MAX_TRACKED = 10_000;

    private static final class Attempts {
        private int failures;
        private Instant windowStart;
        private Instant lockedUntil;

        private Attempts(Instant now) {
            this.failures = 1;
            this.windowStart = now;
        }

        private boolean expired(Instant now) {
            return lockedUntil != null ? !now.isBefore(lockedUntil) : !now.isBefore(windowStart.plus(WINDOW));
        }
    }

    private final Clock clock;
    private final Map<String, Attempts> attempts = new LinkedHashMap<>();

    InMemoryLoginThrottleAdapter(Clock clock) {
        this.clock = clock;
    }

    @Override
    public synchronized boolean isLocked(Email email) {
        Attempts entry = attempts.get(email.value());
        return entry != null && entry.lockedUntil != null && clock.instant().isBefore(entry.lockedUntil);
    }

    @Override
    public synchronized void recordFailure(Email email) {
        Instant now = clock.instant();
        Attempts entry = attempts.get(email.value());
        if (entry == null || entry.expired(now)) {
            makeRoom(now);
            attempts.remove(email.value());
            attempts.put(email.value(), new Attempts(now));
            return;
        }
        entry.failures++;
        if (entry.failures >= MAX_FAILURES && entry.lockedUntil == null) {
            entry.lockedUntil = now.plus(LOCK);
        }
    }

    @Override
    public synchronized void reset(Email email) {
        attempts.remove(email.value());
    }

    private void makeRoom(Instant now) {
        if (attempts.size() < MAX_TRACKED) {
            return;
        }
        attempts.values().removeIf(entry -> entry.expired(now));
        Iterator<String> oldest = attempts.keySet().iterator();
        while (attempts.size() >= MAX_TRACKED && oldest.hasNext()) {
            oldest.next();
            oldest.remove();
        }
    }
}
