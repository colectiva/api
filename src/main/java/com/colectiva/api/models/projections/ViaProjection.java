package com.colectiva.api.models.projections;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.geo.maps.Via;
import com.colectiva.api.models.geo.maps.ViaCategory;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalDateTime;

@Projection(name = "populated", types = { Via.class })
public interface ViaProjection {
    Long getId();
    String getName();
    ViaCategory getCategory();
    LocalDateTime getCreatedAt();
    LocalDateTime getUpdatedAt();
    LocalDateTime getDeletedAt();
}

