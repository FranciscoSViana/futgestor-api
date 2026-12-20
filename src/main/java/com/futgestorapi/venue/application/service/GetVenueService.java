package com.futgestorapi.venue.application.service;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.venue.application.port.in.GetVenueUseCase;
import com.futgestorapi.venue.application.port.out.LoadVenuePort;
import com.futgestorapi.venue.application.result.VenueResult;
import com.futgestorapi.venue.domain.exception.VenueNotFoundException;
import com.futgestorapi.venue.domain.model.VenueId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@Service
@Transactional(readOnly = true)
public class GetVenueService implements GetVenueUseCase {

    private final LoadVenuePort loadVenuePort;
    private final Clock clock;

    public GetVenueService(LoadVenuePort loadVenuePort, Clock clock) {
        this.loadVenuePort = loadVenuePort;
        this.clock = clock;
    }

    @Override
    public VenueResult execute(GroupId groupId, VenueId venueId) {
        return loadVenuePort
                .findByIdAndGroup(venueId, groupId)
                .map(venue -> VenueResult.from(venue, YearMonth.now(clock)))
                .orElseThrow(VenueNotFoundException::new);
    }
}
