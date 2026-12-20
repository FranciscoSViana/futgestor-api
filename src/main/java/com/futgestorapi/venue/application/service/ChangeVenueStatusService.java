package com.futgestorapi.venue.application.service;

import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.venue.application.command.ChangeVenueStatusCommand;
import com.futgestorapi.venue.application.port.in.ChangeVenueStatusUseCase;
import com.futgestorapi.venue.application.port.out.LoadVenuePort;
import com.futgestorapi.venue.application.port.out.SaveVenuePort;
import com.futgestorapi.venue.application.result.VenueResult;
import com.futgestorapi.venue.domain.exception.VenueNotFoundException;
import com.futgestorapi.venue.domain.model.Venue;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@Service
@Transactional
public class ChangeVenueStatusService implements ChangeVenueStatusUseCase {

    private final ManagerAccess managerAccess;
    private final LoadVenuePort loadVenuePort;
    private final SaveVenuePort saveVenuePort;
    private final Clock clock;

    public ChangeVenueStatusService(
            ManagerAccess managerAccess, LoadVenuePort loadVenuePort, SaveVenuePort saveVenuePort, Clock clock) {
        this.managerAccess = managerAccess;
        this.loadVenuePort = loadVenuePort;
        this.saveVenuePort = saveVenuePort;
        this.clock = clock;
    }

    @Override
    public VenueResult execute(ChangeVenueStatusCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        Venue venue = loadVenuePort
                .findByIdAndGroup(command.venueId(), command.groupId())
                .orElseThrow(VenueNotFoundException::new);
        return VenueResult.from(saveVenuePort.save(command.action().applyTo(venue)), YearMonth.now(clock));
    }
}
