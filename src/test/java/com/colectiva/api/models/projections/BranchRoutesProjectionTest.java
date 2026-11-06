package com.colectiva.api.models.projections;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.RouteCondition;
import com.colectiva.api.models.tide.NetworkStation;
import org.junit.jupiter.api.Test;
import org.springframework.data.projection.ProjectionFactory;
import org.springframework.data.projection.SpelAwareProxyProjectionFactory;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BranchRoutesProjectionTest {

    private final ProjectionFactory projectionFactory = new SpelAwareProxyProjectionFactory();

    @Test
    void projectsRoutesConditionsAndOnlyStationIdAndName() {
        NetworkStation station = new NetworkStation();
        station.setId(11L);
        station.setName("Hidrómetro");

        RouteCondition condition = new RouteCondition();
        condition.setId(21L);
        condition.setStation(station);
        condition.setMinLevel(1.5);
        condition.setMaxLevel(3.0);

        Route route = new Route();
        route.setId(31L);
        route.setName("Ruta principal");
        route.setDescription("Descripción");
        route.setOriginal(true);
        route.setConditions(List.of(condition));

        Branch branch = new Branch();
        branch.setId(41L);
        branch.setName("Ramal norte");
        branch.setRoutes(List.of(route));

        BranchRoutesProjection projection =
                projectionFactory.createProjection(BranchRoutesProjection.class, branch);
        RouteListProjection routeProjection = projection.getRoutes().getFirst();
        RouteConditionListProjection conditionProjection = routeProjection.getConditions().getFirst();

        assertEquals(41L, projection.getId());
        assertEquals("Ramal norte", projection.getName());
        assertEquals(31L, routeProjection.getId());
        assertEquals("Ruta principal", routeProjection.getName());
        assertEquals(21L, conditionProjection.getId());
        assertEquals(1.5, conditionProjection.getMinLevel());
        assertEquals(11L, conditionProjection.getStation().getId());
        assertEquals("Hidrómetro", conditionProjection.getStation().getName());
    }
}
