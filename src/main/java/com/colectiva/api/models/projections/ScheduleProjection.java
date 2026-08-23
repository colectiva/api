package com.colectiva.api.models.projections;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.Schedule;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Projection(name="populated", types = { Schedule.class })
public interface ScheduleProjection {
    Long getId();
    RouteProjection getRoute();
    Dock getDock();
    LocalTime getTime();
    LocalDateTime getDeletedAt();
}
