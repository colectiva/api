package com.colectiva.api.repositories;

import com.colectiva.api.models.Route;
import com.colectiva.api.models.projections.ItineraryProjection;
import com.colectiva.api.models.projections.RouteProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

@RepositoryRestResource(
        collectionResourceRel = "routes",
        path = "routes",
        excerptProjection = RouteProjection.class
)
public interface RouteRepository extends JpaRepository<Route, Long> {

}