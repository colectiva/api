package com.colectiva.api.models.geo.foundations.nodes;

import com.colectiva.api.models.geo.foundations.edges.Navigable;
import com.colectiva.api.models.geo.foundations.edges.Serviceable;
import com.colectiva.api.models.geo.foundations.edges.Walkable;
import org.springframework.data.rest.core.config.Projection;

import java.util.Set;

@Projection(name = "inlineRoutes", types = { Point.class })
public interface PointProjection {
    Long getId();
    Double getLatitude();
    Double getLongitude();
    String getSignature();
    Set<Navigable> getNavigableRoutes(); // Esto fuerza a que devuelva la lista
    Set<Walkable> getWalkableRoutes();
    Set<Serviceable> getServiceableRoutes();
}
