package com.colectiva.api.models.geo.foundations.nodes.dto;

public record WalkableRouteRequest(
        Long targetId,
        double distance,
        String via
) {}
