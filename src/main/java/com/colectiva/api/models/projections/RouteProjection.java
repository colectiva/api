package com.colectiva.api.models.projections;

import com.colectiva.api.models.Company;
import com.colectiva.api.models.Route;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalDateTime;

@Projection(name = "populated", types = { Route.class })
public interface RouteProjection {

    Long getId();
    String getName();
    String getDescription();
    String getAvailability();
    ItineraryProjection getItinerary();
    Company getCompany();

    LocalDateTime getCreatedAt();
    LocalDateTime getUpdatedAt();
    LocalDateTime getDeletedAt();

}
