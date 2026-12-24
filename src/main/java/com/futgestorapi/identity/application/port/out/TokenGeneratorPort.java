package com.futgestorapi.identity.application.port.out;

public interface TokenGeneratorPort {

    /**
     * Gera um token aleatório, imprevisível e seguro para ir em um link.
     */
    String newToken();

    /**
     * Hash determinístico do token, que é o que se guarda e se consulta no banco.
     */
    String hash(String token);
}
