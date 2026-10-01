package com.colectiva.api.models.tide.projections;

import com.colectiva.api.models.tide.NetworkStation;
import com.colectiva.api.models.tide.Tide;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.rest.core.config.Projection;

import java.sql.Timestamp;

@Projection(name = "full", types = { NetworkStation.class })
public interface NetworkStationFullProjection {
    Long getId();
    String getName();
    Double getLatitude();
    Double getLongitude();
    String getRiver();
    Double getWarningLevel();
    Double getEvacuationLevel();
    Double getLowTideLevel();
    NetworkSourceFullProjection getSource();
    @Value("#{target.stationsToSync != null ? target.stationsToSync.sync : false}")
    Boolean getSync();
    @Value("#{@tideRepository.findFirstByStationIdAndForecastFalseOrderByStartDesc(target.id)}")
    TideSimpleProjection getLastTide();
}


