package com.colectiva.api.models.geo.foundations.nodes.dto;

public record ServiceableRouteRequest(
        Long targetId,
        double distance,
        String via,
        String route,
        int sequence
) {}