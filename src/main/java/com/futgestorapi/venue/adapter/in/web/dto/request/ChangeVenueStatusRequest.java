package com.futgestorapi.venue.adapter.in.web.dto.request;

import com.futgestorapi.venue.domain.model.VenueStatusAction;
import jakarta.validation.constraints.NotNull;

public record ChangeVenueStatusRequest(@NotNull VenueStatusAction action) {
}
