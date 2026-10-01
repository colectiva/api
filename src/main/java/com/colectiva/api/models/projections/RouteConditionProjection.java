package com.colectiva.api.models.projections;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.RouteCondition;
import com.colectiva.api.models.tide.projections.NetworkStationDepartureProjection;
import com.colectiva.api.models.tide.projections.NetworkStationFullProjection;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalDateTime;

@Projection(name = "full", types = { RouteCondition.class })
public interface RouteConditionProjection {
    Long getId();
    //RouteNoBranchProjection getRoute();
    NetworkStationDepartureProjection getStation();
    Double getMinLevel();
    Double getMaxLevel();
    LocalDateTime getCreatedAt();
    LocalDateTime getUpdatedAt();
    LocalDateTime getDeletedAt();

}
