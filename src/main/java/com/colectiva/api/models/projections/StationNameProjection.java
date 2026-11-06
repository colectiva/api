package com.colectiva.api.models.projections;

import com.colectiva.api.models.tide.NetworkStation;
import org.springframework.data.rest.core.config.Projection;

@Projection(name = "stationName", types = { NetworkStation.class })
public interface StationNameProjection {
    Long getId();
    String getName();
}
