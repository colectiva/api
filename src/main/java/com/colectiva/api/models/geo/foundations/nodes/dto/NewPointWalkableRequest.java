package com.colectiva.api.models.geo.foundations.nodes.dto;

public record NewPointWalkableRequest(
        double latitude, double longitude, double distance,
        String via
) {}
