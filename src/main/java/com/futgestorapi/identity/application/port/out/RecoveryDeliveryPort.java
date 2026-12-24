package com.futgestorapi.identity.application.port.out;

import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.RecoveryChannel;
import com.futgestorapi.identity.domain.model.UserId;

import java.time.Instant;

/**
 * Um canal de entrega do link de redefinição (e-mail, WhatsApp, Telegram...). Cada canal é um adaptador:
 * para ligar um canal novo basta um adaptador que implemente esta porta e o valor no enum RecoveryChannel.
 * <p>
 * Quem implementa deve respeitar a LGPD (só usar telefone/contato com consentimento da pessoa) e nunca
 * registrar o link nem dados de contato em log. Se não conseguir entregar, lança exceção.
 */
public interface RecoveryDeliveryPort {

    RecoveryChannel channel();

    void deliver(UserId userId, Email email, String fullName, String link, Instant expiresAt);
}
