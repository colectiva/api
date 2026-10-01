package com.colectiva.api.models.tide.projections;

import com.colectiva.api.models.tide.NetworkStation;
import org.springframework.data.rest.core.config.Projection;

@Projection(name = "departure", types = { NetworkStation.class })
public interface NetworkStationDepartureProjection {
    Long getId();
    String getName();
    Double getLatitude();
    Double getLongitude();
    String getRiver();
    Double getWarningLevel();
    Double getEvacuationLevel();
    Double getLowTideLevel();
}
