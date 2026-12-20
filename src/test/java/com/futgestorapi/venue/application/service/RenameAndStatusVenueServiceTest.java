package com.futgestorapi.venue.application.service;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.venue.application.command.ChangeVenueStatusCommand;
import com.futgestorapi.venue.application.command.RenameVenueCommand;
import com.futgestorapi.venue.application.port.out.LoadVenuePort;
import com.futgestorapi.venue.application.port.out.SaveVenuePort;
import com.futgestorapi.venue.application.result.VenueResult;
import com.futgestorapi.venue.domain.exception.VenueNotFoundException;
import com.futgestorapi.venue.domain.model.Venue;
import com.futgestorapi.venue.domain.model.VenueStatusAction;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RenameAndStatusVenueServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC);

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final Venue venue = Venue.create(group, "Quadra Central", Money.of("1410"), YearMonth.of(2026, 9));

    @Mock
    private ManagerAccess managerAccess;

    @Mock
    private LoadVenuePort loadVenuePort;

    @Mock
    private SaveVenuePort saveVenuePort;

    private RenameVenueService renameService;
    private ChangeVenueStatusService statusService;

    @BeforeEach
    void setUp() {
        renameService = new RenameVenueService(managerAccess, loadVenuePort, saveVenuePort, CLOCK);
        statusService = new ChangeVenueStatusService(managerAccess, loadVenuePort, saveVenuePort, CLOCK);
    }

    @Test
    void renamesTheVenue() {
        when(loadVenuePort.findByIdAndGroup(venue.id(), group)).thenReturn(Optional.of(venue));
        when(saveVenuePort.save(any(Venue.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VenueResult result = renameService.execute(
                new RenameVenueCommand(group, venue.id(), "Quadra Coberta", "gestor@it.test"));

        assertThat(result.name()).isEqualTo("Quadra Coberta");
    }

    @Test
    void renameOfUnknownVenueIsNotFound() {
        when(loadVenuePort.findByIdAndGroup(venue.id(), group)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> renameService.execute(
                new RenameVenueCommand(group, venue.id(), "Outro nome", "gestor@it.test")))
                .isInstanceOf(VenueNotFoundException.class);
    }

    @Test
    void deactivatesAndReactivates() {
        when(loadVenuePort.findByIdAndGroup(venue.id(), group)).thenReturn(Optional.of(venue));
        when(saveVenuePort.save(any(Venue.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VenueResult deactivated = statusService.execute(
                new ChangeVenueStatusCommand(group, venue.id(), VenueStatusAction.DEACTIVATE, "gestor@it.test"));
        assertThat(deactivated.active()).isFalse();

        when(loadVenuePort.findByIdAndGroup(venue.id(), group))
                .thenReturn(Optional.of(venue.deactivate()));
        VenueResult reactivated = statusService.execute(
                new ChangeVenueStatusCommand(group, venue.id(), VenueStatusAction.REACTIVATE, "gestor@it.test"));
        assertThat(reactivated.active()).isTrue();
    }
}
