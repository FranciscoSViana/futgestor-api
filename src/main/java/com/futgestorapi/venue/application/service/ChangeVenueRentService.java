package com.futgestorapi.venue.application.service;

import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.venue.application.command.ChangeVenueRentCommand;
import com.futgestorapi.venue.application.port.in.ChangeVenueRentUseCase;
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
public class ChangeVenueRentService implements ChangeVenueRentUseCase {

    private final ManagerAccess managerAccess;
    private final LoadVenuePort loadVenuePort;
    private final SaveVenuePort saveVenuePort;
    private final Clock clock;

    public ChangeVenueRentService(
            ManagerAccess managerAccess, LoadVenuePort loadVenuePort, SaveVenuePort saveVenuePort, Clock clock) {
        this.managerAccess = managerAccess;
        this.loadVenuePort = loadVenuePort;
        this.saveVenuePort = saveVenuePort;
        this.clock = clock;
    }

    @Override
    public VenueResult execute(ChangeVenueRentCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        YearMonth currentMonth = YearMonth.now(clock);
        Venue venue = loadVenuePort
                .findByIdAndGroup(command.venueId(), command.groupId())
                .orElseThrow(VenueNotFoundException::new);
        Venue changed = venue.changeRent(command.effectiveFrom(), command.monthlyRent(), currentMonth);
        return VenueResult.from(saveVenuePort.save(changed), currentMonth);
    }
}
