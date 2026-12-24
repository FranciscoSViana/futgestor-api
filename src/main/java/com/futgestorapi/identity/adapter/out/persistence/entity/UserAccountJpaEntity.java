package com.futgestorapi.identity.adapter.out.persistence.entity;

import com.futgestorapi.identity.domain.model.UserStatus;
import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "app_user")
public class UserAccountJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String email;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status;

    @Column(name = "password_hash")
    private String passwordHash;

    protected UserAccountJpaEntity() {
        // exigido pelo JPA
    }

    public UserAccountJpaEntity(UUID id, String email, String fullName, UserStatus status, String passwordHash) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.status = status;
        this.passwordHash = passwordHash;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public UserStatus getStatus() {
        return status;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
