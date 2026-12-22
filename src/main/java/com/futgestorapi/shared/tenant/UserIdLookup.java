package com.futgestorapi.shared.tenant;

import java.util.Optional;
import java.util.UUID;

/**
 * Descobre o id da conta a partir do nome de usuário da sessão (o e-mail). Implementado pela identidade.
 */
public interface UserIdLookup {

    Optional<UUID> findUserId(String username);
}
