package com.colectiva.api.models.geo.foundations.nodes.dto;

import com.colectiva.api.models.geo.foundations.edges.Capacity;
import com.colectiva.api.models.geo.foundations.nodes.Point;

public record NavigableRouteRequest(
        Long targetId,
        double distance,
        String via,
        double depth,
        int capacity
) {}

