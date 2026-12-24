package com.futgestorapi.member.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "member")
public class MemberJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "phone", length = 11)
    private String phone;

    @Column(name = "playing_position", nullable = false, length = 20)
    private String playingPosition;

    @Column(name = "joined_on", nullable = false)
    private LocalDate joinedOn;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "linked_user_id")
    private UUID linkedUserId;

    protected MemberJpaEntity() {
    }

    public MemberJpaEntity(
            UUID id,
            UUID groupId,
            String fullName,
            String phone,
            String playingPosition,
            LocalDate joinedOn,
            String notes,
            String status,
            UUID linkedUserId) {
        this.id = id;
        this.groupId = groupId;
        this.fullName = fullName;
        this.phone = phone;
        this.playingPosition = playingPosition;
        this.joinedOn = joinedOn;
        this.notes = notes;
        this.status = status;
        this.linkedUserId = linkedUserId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getPlayingPosition() {
        return playingPosition;
    }

    public LocalDate getJoinedOn() {
        return joinedOn;
    }

    public String getNotes() {
        return notes;
    }

    public String getStatus() {
        return status;
    }

    public UUID getLinkedUserId() {
        return linkedUserId;
    }
}
