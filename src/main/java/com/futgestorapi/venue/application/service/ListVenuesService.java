package com.futgestorapi.venue.application.service;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.venue.application.port.in.ListVenuesUseCase;
import com.futgestorapi.venue.application.port.out.ListVenuesPort;
import com.futgestorapi.venue.application.result.VenueResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ListVenuesService implements ListVenuesUseCase {

    private final ListVenuesPort listVenuesPort;
    private final Clock clock;

    public ListVenuesService(ListVenuesPort listVenuesPort, Clock clock) {
        this.listVenuesPort = listVenuesPort;
        this.clock = clock;
    }

    @Override
    public List<VenueResult> execute(GroupId groupId) {
        YearMonth currentMonth = YearMonth.now(clock);
        return listVenuesPort.findByGroup(groupId).stream()
                .map(venue -> VenueResult.from(venue, currentMonth))
                .toList();
    }
}
