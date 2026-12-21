package com.colectiva.api.repositories;

import com.colectiva.api.models.Role;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.projections.ItineraryProjection;
import com.colectiva.api.models.projections.RouteProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.security.access.prepost.PreAuthorize;

@RepositoryRestResource(
        collectionResourceRel = "routes",
        path = "routes",
        excerptProjection = RouteProjection.class
)
public interface RouteRepository extends JpaRepository<Route, Long> {


    @Override
    @PreAuthorize("hasAuthority('Route.Manage')")
    <S extends Route> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Route.Delete')")
    void deleteById(Long id);

    @Override
    @PreAuthorize("hasAuthority('Route.Delete')")
    void delete(Route entity);


}