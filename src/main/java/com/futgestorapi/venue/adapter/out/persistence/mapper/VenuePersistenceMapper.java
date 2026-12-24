package com.futgestorapi.venue.adapter.out.persistence.mapper;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.shared.domain.model.PriceSchedule;
import com.futgestorapi.venue.adapter.out.persistence.entity.VenueJpaEntity;
import com.futgestorapi.venue.adapter.out.persistence.entity.VenueRentJpaEmbeddable;
import com.futgestorapi.venue.domain.model.Venue;
import com.futgestorapi.venue.domain.model.VenueId;

import java.time.YearMonth;
import java.util.List;

public final class VenuePersistenceMapper {

    private VenuePersistenceMapper() {
    }

    public static Venue toDomain(VenueJpaEntity entity) {
        List<PriceSchedule.Entry> entries = entity.getRents().stream()
                .map(rent -> new PriceSchedule.Entry(
                        YearMonth.from(rent.getEffectiveFrom()), Money.of(rent.getAmount())))
                .toList();
        return new Venue(
                new VenueId(entity.getId()),
                new GroupId(entity.getGroupId()),
                entity.getName(),
                entity.isActive(),
                new PriceSchedule(entries));
    }

    public static VenueJpaEntity toEntity(Venue venue) {
        List<VenueRentJpaEmbeddable> rents = venue.rent().entries().stream()
                .map(entry -> new VenueRentJpaEmbeddable(
                        entry.effectiveFrom().atDay(1), entry.amount().amount()))
                .toList();
        return new VenueJpaEntity(
                venue.id().value(), venue.groupId().value(), venue.name(), venue.active(), rents);
    }
}