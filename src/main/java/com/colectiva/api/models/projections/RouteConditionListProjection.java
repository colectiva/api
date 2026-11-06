package com.colectiva.api.models.projections;

import com.colectiva.api.models.RouteCondition;
import org.springframework.data.rest.core.config.Projection;

@Projection(name = "routeConditionList", types = { RouteCondition.class })
public interface RouteConditionListProjection {
    Long getId();
    StationNameProjection getStation();
    Double getMinLevel();
    Double getMaxLevel();
}
