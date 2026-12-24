package com.futgestorapi.identity.adapter.out.security;

import com.futgestorapi.identity.application.port.out.SignupThrottlePort;
import com.futgestorapi.identity.domain.model.Email;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Limites do formulário de cadastro, em memória e com tamanho máximo: por padrão 10 pedidos por IP e 3 por e-mail a
 * cada hora. Com mais de uma instância cada uma conta separado; quando houver escala, troca-se por Redis/banco sem
 * mexer no serviço. Captcha entra depois, na frente deste limite.
 */
@Component
class InMemorySignupThrottleAdapter implements SignupThrottlePort {

    static final Duration WINDOW = Duration.ofHours(1);
    static final int MAX_TRACKED = 10_000;

    private static final class Window {
        private final Instant start;
        private int requests;

        private Window(Instant start) {
            this.start = start;
        }
    }

    private final Clock clock;
    private final int maxPerIp;
    private final int maxPerEmail;
    private final Map<String, Window> ipWindows = new LinkedHashMap<>();
    private final Map<String, Window> emailWindows = new LinkedHashMap<>();

    @Autowired
    InMemorySignupThrottleAdapter(
            Clock clock,
            @Value("${futgestor.signup.max-per-ip:10}") int maxPerIp,
            @Value("${futgestor.signup.max-per-email:3}") int maxPerEmail) {
        this.clock = clock;
        this.maxPerIp = maxPerIp;
        this.maxPerEmail = maxPerEmail;
    }

    @Override
    public synchronized boolean tryAcquireIp(String ipHash) {
        return tryAcquire(ipWindows, ipHash, maxPerIp);
    }

    @Override
    public synchronized boolean tryAcquireEmail(Email email) {
        return tryAcquire(emailWindows, email.value(), maxPerEmail);
    }

    private boolean tryAcquire(Map<String, Window> windows, String key, int max) {
        Instant now = clock.instant();
        Window window = windows.get(key);
        if (window == null || !now.isBefore(window.start.plus(WINDOW))) {
            makeRoom(windows, now);
            windows.remove(key);
            window = new Window(now);
            windows.put(key, window);
        }
        if (window.requests >= max) {
            return false;
        }
        window.requests++;
        return true;
    }

    private void makeRoom(Map<String, Window> windows, Instant now) {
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
