package com.futgestorapi.group.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "football_group")
public class FootballGroupJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private String slug;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "logo_url")
    private String logoUrl;

    @Column(name = "primary_color", nullable = false)
    private String primaryColor;

    @Column(name = "secondary_color", nullable = false)
    private String secondaryColor;

    @Column(name = "accent_color", nullable = false)
    private String accentColor;

    @Column(name = "founded_year")
    private Short foundedYear;

    protected FootballGroupJpaEntity() {
        // exigido pelo JPA
    }

    public FootballGroupJpaEntity( // NOVO
            UUID id, String slug, String name, boolean active, String logoUrl, // NOVO
            String primaryColor, String secondaryColor, String accentColor, Short foundedYear) { // NOVO
        this.id = id; // NOVO
        this.slug = slug; // NOVO
        this.name = name; // NOVO
        this.active = active; // NOVO
        this.logoUrl = logoUrl; // NOVO
        this.primaryColor = primaryColor; // NOVO
        this.secondaryColor = secondaryColor; // NOVO
        this.accentColor = accentColor; // NOVO
        this.foundedYear = foundedYear; // NOVO
    } // NOVO

    public UUID getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }

    public String getLogoUrl() {
        return logoUrl;
    }

    public String getPrimaryColor() {
        return primaryColor;
    }

    public String getSecondaryColor() {
        return secondaryColor;
    }

    public String getAccentColor() {
        return accentColor;
    }

    public Short getFoundedYear() {
        return foundedYear;
    }
}
