package com.futgestorapi.venue.adapter.out.persistence.mapper;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.venue.adapter.out.persistence.entity.VenueJpaEntity;
import com.futgestorapi.venue.domain.model.Venue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class VenuePersistenceMapperTest {

    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);

    private final Venue venue = Venue.create(
                    new GroupId(UUID.randomUUID()), "Quadra Central", Money.of("1410"), YearMonth.of(2026, 9))
            .changeRent(YearMonth.of(2027, 1), Money.of("1500"), DEC_2026);

    @Test
    void roundTripKeepsEverything() {
        Venue back = VenuePersistenceMapper.toDomain(VenuePersistenceMapper.toEntity(venue));

        assertThat(back).isEqualTo(venue);
    }

    @Test
    void rentMonthsAreStoredAsTheFirstDay() {
        VenueJpaEntity entity = VenuePersistenceMapper.toEntity(venue);

        assertThat(entity.getRents())
                .extracting(rent -> rent.getEffectiveFrom())
                .containsExactlyInAnyOrder(LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 1));
    }
}
