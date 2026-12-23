package com.futgestorapi.identity.domain.model;

import java.util.Objects;

/**
 * Conta de acesso ao sistema. A senha nunca é guardada: só o hash, gerado por um adaptador
 * (passo 2). Uma conta convidada nasce PENDING, sem hash, e só vira ACTIVE ao definir a senha.
 */
public record UserAccount(UserId id, Email email, String fullName, UserStatus status, String passwordHash) {

    public UserAccount {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(email, "email must not be null");
        Objects.requireNonNull(fullName, "fullName must not be null");
        Objects.requireNonNull(status, "status must not be null");
        fullName = fullName.strip();
        if (fullName.isEmpty()) {
            throw new IllegalArgumentException("fullName must not be blank");
        }
        if (status == UserStatus.PENDING && passwordHash != null) {
            throw new IllegalArgumentException("A pending account cannot have a password");
        }
        if (status == UserStatus.ACTIVE && (passwordHash == null || passwordHash.isBlank())) {
            throw new IllegalArgumentException("An active account requires a password hash");
        }
    }

    public static UserAccount invite(UserId id, Email email, String fullName) {
        return new UserAccount(id, email, fullName, UserStatus.PENDING, null);
    }

    public UserAccount activate(String newPasswordHash) {
        if (status != UserStatus.PENDING) {
            throw new IllegalStateException("Only a pending account can be activated");
        }
        return new UserAccount(id, email, fullName, UserStatus.ACTIVE, newPasswordHash);
    }

    /**
     * Troca a senha de uma conta ativa (redefinicao por link). Guarda so o hash.
     */
    public UserAccount withPassword(String newPasswordHash) { // NOVO
        if (status != UserStatus.ACTIVE) {
            throw new IllegalStateException("Only an active account can change its password");
        }
        return new UserAccount(id, email, fullName, status, newPasswordHash);
    }

    public UserAccount disable() {
        return new UserAccount(id, email, fullName, UserStatus.DISABLED, passwordHash);
    }

    public boolean canLogin() {
        return status == UserStatus.ACTIVE;
    }

    /**
     * Evita vazar o hash da senha em logs.
     */
    @Override
    public String toString() {
        return "UserAccount[id=" + id + ", email=" + email + ", status=" + status + "]";
    }
}
