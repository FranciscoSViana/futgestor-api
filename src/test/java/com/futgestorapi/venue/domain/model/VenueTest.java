package com.futgestorapi.venue.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.venue.domain.exception.InvalidVenueDataException;
import com.futgestorapi.venue.domain.exception.InvalidVenueStateException;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VenueTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final YearMonth DEC_2026 = YearMonth.of(2026, 12);
    private static final YearMonth JAN_2027 = YearMonth.of(2027, 1);

    private Venue newVenue() {
        return Venue.create(GROUP, "  Quadra   do Zé ", Money.of("1410"), JAN_2027);
    }

    @Test
    void createStartsActiveWithTheFirstRentAndNormalizedName() {
        Venue venue = newVenue();

        assertThat(venue.active()).isTrue();
        assertThat(venue.name()).isEqualTo("Quadra do Zé");
        assertThat(venue.groupId()).isEqualTo(GROUP);
        assertThat(venue.rentFor(JAN_2027)).contains(Money.of("1410.00"));
        assertThat(venue.rentFor(DEC_2026)).isEmpty();
    }

    @Test
    void rejectsInvalidNameAndNonPositiveRent() {
        assertThatThrownBy(() -> Venue.create(GROUP, " ", Money.of("1410"), JAN_2027))
                .isInstanceOf(InvalidVenueDataException.class);
        assertThatThrownBy(() -> Venue.create(GROUP, null, Money.of("1410"), JAN_2027))
                .isInstanceOf(InvalidVenueDataException.class);
        assertThatThrownBy(() -> Venue.create(GROUP, "Q".repeat(81), Money.of("1410"), JAN_2027))
                .isInstanceOf(InvalidVenueDataException.class);
        assertThatThrownBy(() -> Venue.create(GROUP, "Quadra", Money.ZERO, JAN_2027))
                .isInstanceOf(InvalidVenueDataException.class);
        assertThatThrownBy(() -> Venue.create(GROUP, "Quadra", Money.of("-5"), JAN_2027))
                .isInstanceOf(InvalidVenueDataException.class);
    }

    @Test
    void changeRentKeepsTheHistory() {
        Venue venue = newVenue().changeRent(YearMonth.of(2027, 7), Money.of("1500"), YearMonth.of(2027, 3));

        assertThat(venue.rentFor(YearMonth.of(2027, 6))).contains(Money.of("1410.00"));
        assertThat(venue.rentFor(YearMonth.of(2027, 7))).contains(Money.of("1500.00"));
    }

    @Test
    void changeRentRejectsPastMonthsAndNonPositiveValues() {
        Venue venue = newVenue();

        assertThatThrownBy(() -> venue.changeRent(YearMonth.of(2027, 2), Money.of("1500"), YearMonth.of(2027, 6)))
                .isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> venue.changeRent(YearMonth.of(2027, 7), Money.ZERO, YearMonth.of(2027, 6)))
                .isInstanceOf(InvalidVenueDataException.class);
    }

    @Test
    void renameKeepsEverythingElse() {
        Venue venue = newVenue();

        Venue renamed = venue.rename("Arena Nova");

        assertThat(renamed.id()).isEqualTo(venue.id());
        assertThat(renamed.name()).isEqualTo("Arena Nova");
        assertThat(renamed.rent()).isEqualTo(venue.rent());
    }

    @Test
    void deactivateAndReactivateCycleWithInvalidRepeats() {
        Venue inactive = newVenue().deactivate();
        assertThat(inactive.active()).isFalse();

        assertThat(inactive.reactivate().active()).isTrue();
        assertThatThrownBy(inactive::deactivate).isInstanceOf(InvalidVenueStateException.class);
        assertThatThrownBy(() -> newVenue().reactivate()).isInstanceOf(InvalidVenueStateException.class);
    }

    @Test
    void inactiveVenueCannotBeRenamedOrHaveItsRentChanged() {
        Venue inactive = newVenue().deactivate();

        assertThatThrownBy(() -> inactive.rename("Outro")).isInstanceOf(InvalidVenueStateException.class);
        assertThatThrownBy(() -> inactive.changeRent(YearMonth.of(2027, 7), Money.of("1500"), YearMonth.of(2027, 3)))
                .isInstanceOf(InvalidVenueStateException.class);
    }
}
