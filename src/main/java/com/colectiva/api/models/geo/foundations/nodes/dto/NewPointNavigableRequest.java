package com.colectiva.api.models.geo.foundations.nodes.dto;

import com.colectiva.api.models.geo.foundations.edges.Capacity;

public record NewPointNavigableRequest(
        double latitude, double longitude, double distance,
        String via, double depth, int capacity
) {}

