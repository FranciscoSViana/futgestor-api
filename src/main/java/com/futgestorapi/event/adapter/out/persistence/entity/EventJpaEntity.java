package com.futgestorapi.event.adapter.out.persistence.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "group_event")
public class EventJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "event_type", nullable = false, length = 12)
    private String eventType;

    @Column(name = "title", nullable = false, length = 80)
    private String title;

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @Column(name = "location", length = 120)
    private String location;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "total_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCost;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "group_event_participant", joinColumns = @JoinColumn(name = "event_id"))
    private List<EventParticipantJpaEmbeddable> participants = new ArrayList<>();

    protected EventJpaEntity() {
    }

    public EventJpaEntity(
            UUID id, UUID groupId, String eventType, String title, LocalDate eventDate, String location,
            String notes, BigDecimal totalCost, List<EventParticipantJpaEmbeddable> participants) {
        this.id = id;
        this.groupId = groupId;
        this.eventType = eventType;
        this.title = title;
        this.eventDate = eventDate;
        this.location = location;
        this.notes = notes;
        this.totalCost = totalCost;
        this.participants = new ArrayList<>(participants);
    }

    public UUID getId() {
        return id;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public String getLocation() {
        return location;
    }

    public String getNotes() {
        return notes;
    }

    public BigDecimal getTotalCost() {
        return totalCost;
    }

    public List<EventParticipantJpaEmbeddable> getParticipants() {
        return participants;
    }
}
