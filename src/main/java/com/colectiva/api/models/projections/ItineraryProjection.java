package com.colectiva.api.models.projections;

import com.colectiva.api.models.*;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalDateTime;

@Projection(name = "populated", types = { Itinerary.class })
public interface ItineraryProjection {

    Long getId();
    String getName();
    String getDescription();
    LocalDateTime getCreatedAt();
    LocalDateTime getUpdatedAt();
    Dock getDock();

}

