package com.colectiva.api.services;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.DailyOperation;
import com.colectiva.api.models.OperationStatus;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.RouteCondition;
import com.colectiva.api.models.dto.BranchExpectedRouteDto;
import com.colectiva.api.models.dto.RouteStatus;
import com.colectiva.api.models.tide.NetworkStation;
import com.colectiva.api.models.tide.Tide;
import com.colectiva.api.repositories.DailyOperationRepository;
import com.colectiva.api.repositories.tide.TideRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BranchServiceTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 6);
    private final TideRepository tides = mock(TideRepository.class);
    private final DailyOperationRepository operations = mock(DailyOperationRepository.class);
    private final BranchService service = new BranchService();
    private final Branch branch = new Branch();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "tideRepository", tides);
        ReflectionTestUtils.setField(service, "dailyOperationRepository", operations);
        branch.setId(1L);
        branch.setDepartureTime(LocalTime.of(2, 0));
    }

    @Test
    void noRoutesReturnsUnknownAndPreservesOperation() {
        branch.setRoutes(List.of());
        DailyOperation operation = new DailyOperation();
        operation.setId(8L);
        operation.setOperationDate(DATE);
        operation.setForcedStatus(OperationStatus.DELAYED);
        when(operations.findByBranchIdAndOperationDate(1L, DATE)).thenReturn(Optional.of(operation));

        BranchExpectedRouteDto result = service.evaluateExpectedRoute(branch, DATE);

        assertNull(result.getExpectedRoute());
        assertEquals(RouteStatus.UNKNOWN, result.getStatus());
        assertEquals(OperationStatus.DELAYED, result.getOperation().getForcedStatus());
    }

    @Test
    void boundsAreInclusiveAndOutOfRangeValuesDetermineStatus() {
        Route route = route(10L, true, condition(1L, 1.0, 3.0));
        branch.setRoutes(List.of(route));
        for (double value : List.of(1.0, 3.0, 0.9, 3.1)) {
            tide(1L, value);
            RouteStatus expected = value < 1 ? RouteStatus.LOW_TIDE
                    : value > 3 ? RouteStatus.HIGH_TIDE : RouteStatus.OK;
            assertEquals(expected, service.evaluateExpectedRoute(branch, DATE).getStatus());
        }
        verify(tides, times(4)).findFirstByStationIdAndStartBetweenOrderByStartDescForecastAsc(
                eq(1L), eq(Timestamp.valueOf("2026-11-05 23:00:00")),
                eq(Timestamp.valueOf("2026-11-06 02:00:00")));
    }

    @Test
    void choosesWorstConditionAndMissingMeasurementMakesRouteUnknown() {
        branch.setRoutes(List.of(route(10L, true,
                condition(1L, 1.0, null), condition(2L, null, 2.0))));
        tide(1L, 0.5);
        tide(2L, 4.0);
        assertEquals(RouteStatus.HIGH_TIDE, service.evaluateExpectedRoute(branch, DATE).getStatus());
        when(tides.findFirstByStationIdAndStartBetweenOrderByStartDescForecastAsc(eq(2L), any(), any()))
                .thenReturn(Optional.empty());
        assertEquals(RouteStatus.UNKNOWN, service.evaluateExpectedRoute(branch, DATE).getStatus());
    }

    @Test
    void choosesViableRouteThenClosestKnownAndOriginalOnTie() {
        Route alternative = route(20L, false, condition(2L, 1.0, 3.0));
        Route original = route(10L, true, condition(1L, 1.0, 3.0));
        branch.setRoutes(List.of(alternative, original));
        tide(1L, 2.0);
        tide(2L, 2.0);
        assertEquals(10L, service.evaluateExpectedRoute(branch, DATE).getExpectedRoute().getId());
        tide(1L, 0.0);
        assertEquals(20L, service.evaluateExpectedRoute(branch, DATE).getExpectedRoute().getId());
        tide(2L, 3.5);
        assertEquals(20L, service.evaluateExpectedRoute(branch, DATE).getExpectedRoute().getId());
        tide(2L, 4.0);
        assertEquals(10L, service.evaluateExpectedRoute(branch, DATE).getExpectedRoute().getId());
    }

    @Test
    void noConditionsAreViableAndAllUnknownFallsBackToOriginal() {
        Route alternative = route(20L, false, condition(2L, 1.0, null));
        Route original = route(10L, true, condition(1L, 1.0, null));
        branch.setRoutes(List.of(alternative, original));
        assertEquals(10L, service.evaluateExpectedRoute(branch, DATE).getExpectedRoute().getId());
        alternative.setConditions(List.of());
        BranchExpectedRouteDto result = service.evaluateExpectedRoute(branch, DATE);
        assertEquals(20L, result.getExpectedRoute().getId());
        assertEquals(RouteStatus.OK, result.getStatus());
    }

    private Route route(long id, boolean original, RouteCondition... conditions) {
        Route route = new Route();
        route.setId(id);
        route.setOriginal(original);
        route.setConditions(List.of(conditions));
        return route;
    }

    private RouteCondition condition(long id, Double min, Double max) {
        NetworkStation station = new NetworkStation();
        station.setId(id);
        RouteCondition condition = new RouteCondition();
        condition.setStation(station);
        condition.setMinLevel(min);
        condition.setMaxLevel(max);
        return condition;
    }

    private void tide(long stationId, double value) {
        Tide tide = new Tide();
        tide.setValue(value);
        when(tides.findFirstByStationIdAndStartBetweenOrderByStartDescForecastAsc(eq(stationId), any(), any()))
                .thenReturn(Optional.of(tide));
    }
}
