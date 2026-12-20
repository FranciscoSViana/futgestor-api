package com.futgestorapi.venue.domain.model;

public enum VenueStatusAction {
    DEACTIVATE,
    REACTIVATE;

    public Venue applyTo(Venue venue) {
        return switch (this) {
            case DEACTIVATE -> venue.deactivate();
            case REACTIVATE -> venue.reactivate();
        };
    }
}
