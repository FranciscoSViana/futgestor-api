package com.futgestorapi.venue.application.service;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.venue.application.command.ChangeVenueRentCommand;
import com.futgestorapi.venue.application.port.out.LoadVenuePort;
import com.futgestorapi.venue.application.port.out.SaveVenuePort;
import com.futgestorapi.venue.application.result.VenueResult;
import com.futgestorapi.venue.domain.exception.VenueNotFoundException;
import com.futgestorapi.venue.domain.model.Venue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChangeVenueRentServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC);

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final Venue venue = Venue.create(group, "Quadra Central", Money.of("1410"), YearMonth.of(2026, 9));

    @Mock
    private ManagerAccess managerAccess;

    @Mock
    private LoadVenuePort loadVenuePort;

    @Mock
    private SaveVenuePort saveVenuePort;

    private ChangeVenueRentService service;

    @BeforeEach
    void setUp() {
        service = new ChangeVenueRentService(managerAccess, loadVenuePort, saveVenuePort, CLOCK);
    }

    @Test
    void scheduledAdjustmentKeepsTheCurrentRentAndAddsTheNewOne() {
        when(loadVenuePort.findByIdAndGroup(venue.id(), group)).thenReturn(Optional.of(venue));
        when(saveVenuePort.save(any(Venue.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VenueResult result = service.execute(new ChangeVenueRentCommand(
                group, venue.id(), YearMonth.of(2027, 1), Money.of("1500"), "gestor@it.test"));

        assertThat(result.currentRent()).isEqualByComparingTo("1410.00");
        assertThat(result.rentHistory()).hasSize(2);
        assertThat(result.rentHistory().get(1).amount()).isEqualByComparingTo("1500.00");
    }

    @Test
    void unknownVenueIsNotFound() {
        when(loadVenuePort.findByIdAndGroup(venue.id(), group)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new ChangeVenueRentCommand(
                group, venue.id(), YearMonth.of(2027, 1), Money.of("1500"), "gestor@it.test")))
                .isInstanceOf(VenueNotFoundException.class);
    }

    @Test
    void nonManagerCannotChangeTheRent() {
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(new ChangeVenueRentCommand(
                group, venue.id(), YearMonth.of(2027, 1), Money.of("1500"), "comum@it.test")))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(loadVenuePort, saveVenuePort);
    }
}
