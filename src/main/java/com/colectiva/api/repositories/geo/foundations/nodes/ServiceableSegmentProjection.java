package com.colectiva.api.repositories.geo.foundations.nodes;

public record ServiceableSegmentProjection(
        Long originId,
        Double originLatitude,
        Double originLongitude,
        Long targetId,
        Double targetLatitude,
        Double targetLongitude,
        Integer sequence
) {}
