package com.futgestorapi.identity.adapter.out.security;

import com.futgestorapi.identity.application.port.out.RecoveryThrottlePort;
import com.futgestorapi.identity.domain.model.Email;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * No máximo 3 pedidos de recuperação por e-mail a cada 15 minutos. Evita que o formulário vire ferramenta de
 * spam na caixa de alguém. Memória limitada, como o limite de tentativas de login.
 */
@Component
class InMemoryRecoveryThrottleAdapter implements RecoveryThrottlePort {

    static final int MAX_REQUESTS = 3;
    static final Duration WINDOW = Duration.ofMinutes(15);
    static final int MAX_TRACKED = 10_000;

    private static final class Window {
        private final Instant start;
        private int requests;

        private Window(Instant start) {
            this.start = start;
        }
    }

    private final Clock clock;
    private final Map<String, Window> windows = new LinkedHashMap<>();

    InMemoryRecoveryThrottleAdapter(Clock clock) {
        this.clock = clock;
    }

    @Override
    public synchronized boolean tryAcquire(Email email) {
        Instant now = clock.instant();
        Window window = windows.get(email.value());
        if (window == null || !now.isBefore(window.start.plus(WINDOW))) {
            makeRoom(now);
            windows.remove(email.value());
            window = new Window(now);
            windows.put(email.value(), window);
        }
        if (window.requests >= MAX_REQUESTS) {
            return false;
        }
        window.requests++;
        return true;
    }

    private void makeRoom(Instant now) {
        if (windows.size() < MAX_TRACKED) {
            return;
        }
        windows.values().removeIf(window -> !now.isBefore(window.start.plus(WINDOW)));
        Iterator<String> oldest = windows.keySet().iterator();
        while (windows.size() >= MAX_TRACKED && oldest.hasNext()) {
            oldest.next();
            oldest.remove();
        }
    }
}
