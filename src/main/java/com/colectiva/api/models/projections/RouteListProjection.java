package com.colectiva.api.models.projections;

import com.colectiva.api.models.Route;
import org.springframework.data.rest.core.config.Projection;

import java.util.List;

@Projection(name = "routeList", types = { Route.class })
public interface RouteListProjection {
    Long getId();
    String getName();
    String getDescription();
    Boolean getOriginal();
    List<RouteConditionListProjection> getConditions();
}
