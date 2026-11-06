package com.colectiva.api.services.geo.foundations.nodes.impl;

import java.util.List;

public record NetworkLoadRequest(
        String format,
        String name,
        String signature,
        String routeId,
        List<NodeDto> nodes,
        List<EdgeDto> edges
) {
    public record NodeDto(Long id, Double lat, Double lng) {}
    public record EdgeDto(Long id, Long originId, Long targetId, String type, String via, Double distance, Double depth, Integer capacity,
                          int sequence) {}
}
