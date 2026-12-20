package com.futgestorapi.venue.application.service;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.venue.application.port.out.ListVenuesPort;
import com.futgestorapi.venue.application.port.out.LoadVenuePort;
import com.futgestorapi.venue.application.result.VenueResult;
import com.futgestorapi.venue.domain.exception.VenueNotFoundException;
import com.futgestorapi.venue.domain.model.Venue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetAndListVenuesServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC);

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final Venue central = Venue.create(group, "Central", Money.of("1410"), YearMonth.of(2026, 9));
    private final Venue coberta = Venue.create(group, "Coberta", Money.of("1600"), YearMonth.of(2026, 9));

    @Mock
    private LoadVenuePort loadVenuePort;

    @Mock
    private ListVenuesPort listVenuesPort;

    @Test
    void getReturnsTheVenueWithItsCurrentRent() {
        when(loadVenuePort.findByIdAndGroup(central.id(), group)).thenReturn(Optional.of(central));

        VenueResult result = new GetVenueService(loadVenuePort, CLOCK).execute(group, central.id());

        assertThat(result.name()).isEqualTo("Central");
        assertThat(result.currentRent()).isEqualByComparingTo("1410.00");
    }

    @Test
    void getOfUnknownVenueIsNotFound() {
        when(loadVenuePort.findByIdAndGroup(central.id(), group)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new GetVenueService(loadVenuePort, CLOCK).execute(group, central.id()))
                .isInstanceOf(VenueNotFoundException.class);
    }

    @Test
    void listKeepsThePortOrder() {
        when(listVenuesPort.findByGroup(group)).thenReturn(List.of(central, coberta));

        List<VenueResult> results = new ListVenuesService(listVenuesPort, CLOCK).execute(group);

        assertThat(results).extracting(VenueResult::name).containsExactly("Central", "Coberta");
    }
}
