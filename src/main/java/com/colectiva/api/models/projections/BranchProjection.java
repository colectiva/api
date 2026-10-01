package com.colectiva.api.models.projections;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Company;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.RouteCondition;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Projection(name = "populated", types = { Branch.class })
public interface BranchProjection {

    Long getId();
    String getName();
    Company getCompany();
    String getAvailability();
    LocalTime getDepartureTime();
    DockProjection getDepartureDock();
    LocalDateTime getCreatedAt();
    LocalDateTime getUpdatedAt();
    LocalDateTime getDeletedAt();

}

