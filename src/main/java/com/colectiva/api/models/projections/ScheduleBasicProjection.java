package com.colectiva.api.models.projections;

import com.colectiva.api.models.Dock;

import java.time.LocalTime;

public interface ScheduleBasicProjection {
    Long getId();
    Dock getDock();
    LocalTime getTime();
}
