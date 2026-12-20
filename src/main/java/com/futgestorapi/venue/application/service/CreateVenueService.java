package com.futgestorapi.venue.application.service;

import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.venue.application.command.CreateVenueCommand;
import com.futgestorapi.venue.application.port.in.CreateVenueUseCase;
import com.futgestorapi.venue.application.port.out.SaveVenuePort;
import com.futgestorapi.venue.application.result.VenueResult;
import com.futgestorapi.venue.domain.model.Venue;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@Service
@Transactional
public class CreateVenueService implements CreateVenueUseCase {

    private final ManagerAccess managerAccess;
    private final SaveVenuePort saveVenuePort;
    private final Clock clock;

    public CreateVenueService(ManagerAccess managerAccess, SaveVenuePort saveVenuePort, Clock clock) {
        this.managerAccess = managerAccess;
        this.saveVenuePort = saveVenuePort;
        this.clock = clock;
    }

    @Override
    public VenueResult execute(CreateVenueCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        YearMonth currentMonth = YearMonth.now(clock);
        YearMonth from = command.effectiveFrom() != null ? command.effectiveFrom() : currentMonth;
        Venue venue = Venue.create(command.groupId(), command.name(), command.monthlyRent(), from);
        return VenueResult.from(saveVenuePort.save(venue), currentMonth);
    }
}
