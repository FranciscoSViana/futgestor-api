package com.futgestorapi.venue.application.service;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.venue.application.command.CreateVenueCommand;
import com.futgestorapi.venue.application.port.out.SaveVenuePort;
import com.futgestorapi.venue.application.result.VenueResult;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreateVenueServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneOffset.UTC);

    private final GroupId group = new GroupId(UUID.randomUUID());

    @Mock
    private ManagerAccess managerAccess;

    @Mock
    private SaveVenuePort saveVenuePort;

    private CreateVenueService service;

    @BeforeEach
    void setUp() {
        service = new CreateVenueService(managerAccess, saveVenuePort, CLOCK);
    }

    @Test
    void createsTheVenueStartingInTheCurrentMonthByDefault() {
        when(saveVenuePort.save(any(Venue.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VenueResult result = service.execute(
                new CreateVenueCommand(group, "  Quadra Central ", Money.of("1410"), null, "gestor@it.test"));

        verify(managerAccess).requireManager("gestor@it.test", group);
        assertThat(result.name()).isEqualTo("Quadra Central");
        assertThat(result.active()).isTrue();
        assertThat(result.currentRent()).isEqualByComparingTo("1410.00");
        assertThat(result.rentHistory()).hasSize(1);
        assertThat(result.rentHistory().get(0).effectiveFrom()).isEqualTo(YearMonth.of(2026, 12));
    }

    @Test
    void keepsTheGivenStartMonth() {
        when(saveVenuePort.save(any(Venue.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VenueResult result = service.execute(new CreateVenueCommand(
                group, "Quadra Central", Money.of("1410"), YearMonth.of(2026, 9), "gestor@it.test"));

        assertThat(result.rentHistory().get(0).effectiveFrom()).isEqualTo(YearMonth.of(2026, 9));
        assertThat(result.currentRent()).isEqualByComparingTo("1410.00");
    }

    @Test
    void nonManagerCannotCreate() {
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(
                new CreateVenueCommand(group, "Quadra", Money.of("1410"), null, "comum@it.test")))
                .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(saveVenuePort);
    }
}
