package com.colectiva.api.models.tide.projections;

import com.colectiva.api.models.tide.NetworkSource;
import com.colectiva.api.models.tide.NetworkStation;
import org.springframework.data.rest.core.config.Projection;

@Projection(name = "full", types = { NetworkSource.class })
public interface NetworkSourceFullProjection {
    Long getId();
    String getName();
}

