package com.colectiva.api.models.projections;

import com.colectiva.api.models.Company;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.RouteCondition;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalDateTime;
import java.util.List;

@Projection(name = "populated", types = { Route.class })
public interface RouteProjection {

    Long getId();
    String getName();
    String getDescription();
    ItineraryProjection getItinerary();
    BranchProjection getBranch();
    List<RouteCondition> getConditions();
    LocalDateTime getCreatedAt();
    LocalDateTime getUpdatedAt();
    LocalDateTime getDeletedAt();

}

