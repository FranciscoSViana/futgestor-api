package com.futgestorapi.event.adapter.out.persistence.mapper;

import com.futgestorapi.event.adapter.out.persistence.entity.EventJpaEntity;
import com.futgestorapi.event.adapter.out.persistence.entity.EventParticipantJpaEmbeddable;
import com.futgestorapi.event.domain.model.Event;
import com.futgestorapi.event.domain.model.EventId;
import com.futgestorapi.event.domain.model.EventParticipant;
import com.futgestorapi.event.domain.model.EventType;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EventPersistenceMapper {

    public EventJpaEntity toEntity(Event event) {
        List<EventParticipantJpaEmbeddable> participants = event.participants().stream()
                .map(participant -> new EventParticipantJpaEmbeddable(participant.memberId(), participant.weight()))
                .toList();
        return new EventJpaEntity(
                event.id().value(),
                event.groupId().value(),
                event.type().name(),
                event.title(),
                event.date(),
                event.location(),
                event.notes(),
                event.totalCost(),
                participants);
    }

    public Event toDomain(EventJpaEntity entity) {
        List<EventParticipant> participants = entity.getParticipants().stream()
                .map(participant -> new EventParticipant(participant.getMemberId(), participant.getWeight()))
                .toList();
        return new Event(
                new EventId(entity.getId()),
                new GroupId(entity.getGroupId()),
                EventType.valueOf(entity.getEventType()),
                entity.getTitle(),
                entity.getEventDate(),
                entity.getLocation(),
                entity.getNotes(),
                entity.getTotalCost(),
                participants);
    }
}
