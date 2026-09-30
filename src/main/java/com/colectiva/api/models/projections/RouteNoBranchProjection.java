package com.colectiva.api.models.projections;

import com.colectiva.api.models.Route;
import com.colectiva.api.models.RouteCondition;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalDateTime;
import java.util.List;

@Projection(name = "nobranch", types = { Route.class })
public interface RouteNoBranchProjection {

    Long getId();
    String getName();
    String getDescription();
    //ItineraryProjection getItinerary();
    List<RouteConditionProjection> getConditions();
    LocalDateTime getCreatedAt();
    LocalDateTime getUpdatedAt();
    LocalDateTime getDeletedAt();

}
