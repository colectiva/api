package com.colectiva.api.models.dto;

import java.util.List;

public record DockRouteResponse(
        String routeId,
        Long originDockId,
        Long destinationDockId,
        List<Coordinate> coordinates
) {
    public record Coordinate(int sequence, double latitude, double longitude) {}
}
