package com.futgestorapi.venue.application.port.in;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.venue.application.result.VenueResult;

import java.util.List;

public interface ListVenuesUseCase {

    List<VenueResult> execute(GroupId groupId);
}
