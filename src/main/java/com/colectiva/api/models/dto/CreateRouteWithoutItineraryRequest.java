package com.colectiva.api.models.dto;

public record CreateRouteWithoutItineraryRequest(
        String name,
        String description,
        Long branchId,
        Boolean original
) {}
