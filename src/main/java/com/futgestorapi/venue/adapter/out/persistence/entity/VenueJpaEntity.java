package com.futgestorapi.venue.adapter.out.persistence.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "venue")
public class VenueJpaEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Column(name = "active", nullable = false)
    private boolean active;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "venue_rent", joinColumns = @JoinColumn(name = "venue_id"))
    private List<VenueRentJpaEmbeddable> rents = new ArrayList<>();

    protected VenueJpaEntity() {
    }

    public VenueJpaEntity(UUID id, UUID groupId, String name, boolean active, List<VenueRentJpaEmbeddable> rents) {
        this.id = id;
        this.groupId = groupId;
        this.name = name;
        this.active = active;
        this.rents = new ArrayList<>(rents);
    }

    public UUID getId() {
        return id;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }

    public List<VenueRentJpaEmbeddable> getRents() {
        return rents;
    }
}
