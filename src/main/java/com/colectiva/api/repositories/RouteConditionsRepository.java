package com.colectiva.api.repositories;

import com.colectiva.api.models.RouteCondition;
import com.colectiva.api.models.projections.DockProjection;
import com.colectiva.api.models.projections.RouteConditionProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

@RepositoryRestResource(
        collectionResourceRel = "routeConditions",
        path = "routeConditions",
        excerptProjection = RouteConditionProjection.class
)
public interface RouteConditionsRepository extends JpaRepository<RouteCondition, Long> {
}
