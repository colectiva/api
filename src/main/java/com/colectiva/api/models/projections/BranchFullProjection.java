package com.colectiva.api.models.projections;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Company;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Projection(name = "full", types = { Branch.class })
public interface BranchFullProjection {

    Long getId();
    String getName();
    Company getCompany();
    String getAvailability();
    LocalTime getDepartureTime();
    DockProjection getDepartureDock();
    List<RouteNoBranchProjection> getRoutes();
    LocalDateTime getCreatedAt();
    LocalDateTime getUpdatedAt();
    LocalDateTime getDeletedAt();

}


