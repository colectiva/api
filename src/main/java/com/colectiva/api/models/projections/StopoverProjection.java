package com.colectiva.api.models.projections;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.Stopover;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Projection(name="populated", types = { Stopover.class })
public interface StopoverProjection {
    Long getId();
    Double getDistance();
    Dock getDock();
    Itinerary getItinerary();
}

