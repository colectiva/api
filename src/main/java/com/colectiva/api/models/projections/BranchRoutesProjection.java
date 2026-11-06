package com.colectiva.api.models.projections;

import com.colectiva.api.models.Branch;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalTime;
import java.util.List;

@Projection(name = "branchRoutes", types = { Branch.class })
public interface BranchRoutesProjection {
    Long getId();
    String getName();
    String getAvailability();
    LocalTime getDepartureTime();
    List<RouteListProjection> getRoutes();
}
