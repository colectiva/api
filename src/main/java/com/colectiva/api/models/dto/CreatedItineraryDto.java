package com.colectiva.api.models.dto;

import java.util.List;

public record CreatedItineraryDto(
        Long id,
        String name,
        String description,
        Long dockId,
        List<CreatedStopoverDto> stopovers
) {
    public record CreatedStopoverDto(Long id, Long dockId, int distance) {}
}
