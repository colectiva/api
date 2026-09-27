package com.colectiva.api.models.tide.projections;

import com.colectiva.api.models.tide.Tide;
import org.springframework.data.rest.core.config.Projection;

import java.sql.Timestamp;

@Projection(name = "full", types = { Tide.class })
public interface TideFullProjection {
    String getId();
    Timestamp getStart();
    Timestamp getEnd();
    Double getValue();
    Boolean getForecast();
    Timestamp getLastRetrieved();
    NetworkStationFullProjection getStation();
}


