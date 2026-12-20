package com.futgestorapi.venue.adapter.in.web.mapper;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.venue.adapter.in.web.dto.request.ChangeVenueRentRequest;
import com.futgestorapi.venue.adapter.in.web.dto.request.ChangeVenueStatusRequest;
import com.futgestorapi.venue.adapter.in.web.dto.request.CreateVenueRequest;
import com.futgestorapi.venue.adapter.in.web.dto.response.VenueResponse;
import com.futgestorapi.venue.application.command.ChangeVenueRentCommand;
import com.futgestorapi.venue.application.command.ChangeVenueStatusCommand;
import com.futgestorapi.venue.application.command.CreateVenueCommand;
import com.futgestorapi.venue.application.result.VenueRentResult;
import com.futgestorapi.venue.application.result.VenueResult;
import com.futgestorapi.venue.domain.model.VenueId;
import com.futgestorapi.venue.domain.model.VenueStatusAction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class VenueWebMapperTest {

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final VenueId venueId = new VenueId(UUID.randomUUID());

    @Test
    void createRequestBecomesACommandWithTheParsedMonth() {
        CreateVenueCommand command = VenueWebMapper.toCommand(
                group, new CreateVenueRequest("Quadra Central", new BigDecimal("1410"), "2027-01"), "gestor@it.test");

        assertThat(command.groupId()).isEqualTo(group);
        assertThat(command.name()).isEqualTo("Quadra Central");
        assertThat(command.monthlyRent()).isEqualTo(Money.of("1410"));
        assertThat(command.effectiveFrom()).isEqualTo(YearMonth.of(2027, 1));
        assertThat(command.requestedBy()).isEqualTo("gestor@it.test");
    }

    @Test
    void missingStartMonthStaysNullSoTheServiceDefaultsIt() {
        CreateVenueCommand command = VenueWebMapper.toCommand(
                group, new CreateVenueRequest("Quadra Central", new BigDecimal("1410"), null), "gestor@it.test");

        assertThat(command.effectiveFrom()).isNull();
    }

    @Test
    void rentAndStatusRequestsBecomeCommands() {
        ChangeVenueRentCommand rent = VenueWebMapper.toCommand(
                group, venueId, new ChangeVenueRentRequest("2027-07", new BigDecimal("1500")), "gestor@it.test");
        ChangeVenueStatusCommand status = VenueWebMapper.toCommand(
                group, venueId, new ChangeVenueStatusRequest(VenueStatusAction.DEACTIVATE), "gestor@it.test");

        assertThat(rent.effectiveFrom()).isEqualTo(YearMonth.of(2027, 7));
        assertThat(rent.monthlyRent()).isEqualTo(Money.of("1500"));
        assertThat(rent.venueId()).isEqualTo(venueId);
        assertThat(status.action()).isEqualTo(VenueStatusAction.DEACTIVATE);
    }

    @Test
    void resultBecomesAResponseWithMonthsAsText() {
        VenueResult result = new VenueResult(
                venueId.value(),
                "Quadra Central",
                true,
                new BigDecimal("1410.00"),
                List.of(new VenueRentResult(YearMonth.of(2026, 9), new BigDecimal("1410.00"))));

        VenueResponse response = VenueWebMapper.toResponse(result);

        assertThat(response.id()).isEqualTo(venueId.value());
        assertThat(response.currentRent()).isEqualByComparingTo("1410.00");
        assertThat(response.rentHistory()).hasSize(1);
        assertThat(response.rentHistory().get(0).effectiveFrom()).isEqualTo("2026-09");
    }
}
