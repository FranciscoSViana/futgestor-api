package com.futgestorapi.venue.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameVenueRequest(@NotBlank @Size(min = 2, max = 80) String name) {
}
