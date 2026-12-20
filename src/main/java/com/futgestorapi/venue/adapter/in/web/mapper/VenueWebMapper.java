package com.futgestorapi.venue.adapter.in.web.mapper;

import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.Money;
import com.futgestorapi.venue.adapter.in.web.dto.request.ChangeVenueRentRequest;
import com.futgestorapi.venue.adapter.in.web.dto.request.ChangeVenueStatusRequest;
import com.futgestorapi.venue.adapter.in.web.dto.request.CreateVenueRequest;
import com.futgestorapi.venue.adapter.in.web.dto.request.RenameVenueRequest;
import com.futgestorapi.venue.adapter.in.web.dto.response.VenueRentResponse;
import com.futgestorapi.venue.adapter.in.web.dto.response.VenueResponse;
import com.futgestorapi.venue.application.command.ChangeVenueRentCommand;
import com.futgestorapi.venue.application.command.ChangeVenueStatusCommand;
import com.futgestorapi.venue.application.command.CreateVenueCommand;
import com.futgestorapi.venue.application.command.RenameVenueCommand;
import com.futgestorapi.venue.application.result.VenueResult;
import com.futgestorapi.venue.domain.model.VenueId;

import java.util.List;

public final class VenueWebMapper {

    private VenueWebMapper() {
    }

    public static CreateVenueCommand toCommand(GroupId groupId, CreateVenueRequest request, String requestedBy) {
        return new CreateVenueCommand(
                groupId,
                request.name(),
                Money.of(request.monthlyRent()),
                YearMonthWebMapper.parse(request.effectiveFrom()),
                requestedBy);
    }

    public static RenameVenueCommand toCommand(
            GroupId groupId, VenueId venueId, RenameVenueRequest request, String requestedBy) {
        return new RenameVenueCommand(groupId, venueId, request.name(), requestedBy);
    }

    public static ChangeVenueRentCommand toCommand(
            GroupId groupId, VenueId venueId, ChangeVenueRentRequest request, String requestedBy) {
        return new ChangeVenueRentCommand(
                groupId,
                venueId,
                YearMonthWebMapper.parse(request.effectiveFrom()),
                Money.of(request.monthlyRent()),
                requestedBy);
    }

    public static ChangeVenueStatusCommand toCommand(
            GroupId groupId, VenueId venueId, ChangeVenueStatusRequest request, String requestedBy) {
        return new ChangeVenueStatusCommand(groupId, venueId, request.action(), requestedBy);
    }

    public static VenueResponse toResponse(VenueResult result) {
        List<VenueRentResponse> history = result.rentHistory().stream()
                .map(rent -> new VenueRentResponse(YearMonthWebMapper.format(rent.effectiveFrom()), rent.amount()))
                .toList();
        return new VenueResponse(result.id(), result.name(), result.active(), result.currentRent(), history);
    }
}
