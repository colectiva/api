package com.colectiva.api.models.projections;

import com.colectiva.api.models.Company;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.DockType;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.geo.maps.Via;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalDateTime;

@Projection(name = "populated", types = { Dock.class })
public interface DockProjection {

    Long getId();
    String getName();
    Double getLatitude();
    Double getLongitude();
    Via getVia();
    LocalDateTime getCreatedAt();
    LocalDateTime getUpdatedAt();
    LocalDateTime getDeletedAt();
    DockType getType();

}
