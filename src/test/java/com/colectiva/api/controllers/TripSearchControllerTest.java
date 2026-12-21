package com.colectiva.api.controllers;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.DockType;
import com.colectiva.api.models.OperationStatus;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.dto.BranchExpectedRouteDto;
import com.colectiva.api.models.dto.CombinedTripDto;
import com.colectiva.api.models.dto.RouteStatus;
import com.colectiva.api.models.projections.DailyOperationBasicProjection;
import com.colectiva.api.models.projections.RouteNoBranchProjection;
import com.colectiva.api.repositories.ScheduleRepository;
import com.colectiva.api.services.BranchService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TripSearchControllerTest {
    @Test
    void malformedTimeReturnsBadRequestWithoutCallingRepositories() throws Exception {
        ScheduleRepository repository = mock(ScheduleRepository.class);
        BranchService branchService = mock(BranchService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new TripSearchController(repository, branchService)).build();

        mvc.perform(get("/api/next-trips")
                        .param("origin", "1").param("destination", "2")
                        .param("date", "2026-11-06").param("time", "25:00"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(repository, branchService);
    }

    @Test
    void noDeparturesReturnsEmptyWithoutQueryingDestinations() {
        ScheduleRepository repository = mock(ScheduleRepository.class);
        BranchService branchService = mock(BranchService.class);
        when(repository.findStarts(1L, LocalTime.of(8, 0), "V")).thenReturn(List.of());
        assertEquals(List.of(), new TripSearchController(repository, branchService)
                .findTrips(1L, 2L, "08:00", LocalDate.of(2026, 11, 6)));
        verify(repository, never()).findEnds(anyList(), anyLong());
        verifyNoInteractions(branchService);
    }

    @Test
    void returnsDirectTripsUsingCombinedTripShape() {
        ScheduleRepository repository = mock(ScheduleRepository.class);
        BranchService branchService = mock(BranchService.class);

        Branch branch = new Branch();
        branch.setId(10L);
        branch.setName("Branch");
        branch.setAvailability("V");
        branch.setDepartureTime(LocalTime.of(7, 0));
        branch.setRoutes(List.of());

        Route route = new Route();
        route.setId(20L);
        route.setName("Route");
        route.setDescription("Direct route");
        route.setBranch(branch);
        branch.setRoutes(List.of(route));

        Dock origin = dock(1L, "Origin");
        Dock destination = dock(2L, "Destination");
        Schedule start = schedule(100L, route, origin, LocalTime.of(8, 0));
        Schedule end = schedule(101L, route, destination, LocalTime.of(8, 45));
        RouteNoBranchProjection expectedRoute = mock(RouteNoBranchProjection.class);
        when(expectedRoute.getId()).thenReturn(route.getId());
        when(repository.findStarts(1L, LocalTime.of(8, 0), "V")).thenReturn(List.of(start));
        when(repository.findEnds(List.of(route.getId()), 2L)).thenReturn(List.of(end));
        when(branchService.evaluateExpectedRoute(branch, LocalDate.of(2026, 11, 6)))
                .thenReturn(new BranchExpectedRouteDto(null, expectedRoute, null, RouteStatus.OK));

        List<CombinedTripDto> trips = new TripSearchController(repository, branchService)
                .findTrips(1L, 2L, "08:00", LocalDate.of(2026, 11, 6));

        assertEquals(1, trips.size());
        CombinedTripDto trip = trips.getFirst();
        assertEquals(LocalTime.of(8, 0), trip.departureTime());
        assertEquals(LocalTime.of(8, 45), trip.arrivalTime());
        assertEquals(45, trip.durationMinutes());
        assertEquals(0, trip.transfers());
        assertEquals(1, trip.legs().size());
        assertEquals(1L, trip.legs().getFirst().start().dock().id());
        assertEquals(2L, trip.legs().getFirst().end().dock().id());
        assertEquals(20L, trip.legs().getFirst().route().id());
        assertEquals(10L, trip.legs().getFirst().branch().id());
    }

    @Test
    void appliesCancelledAndForcedRouteRulesLikeCombinedTrips() {
        ScheduleRepository repository = mock(ScheduleRepository.class);
        BranchService branchService = mock(BranchService.class);
        LocalDate date = LocalDate.of(2026, 11, 6);

        Branch branch = new Branch();
        branch.setId(10L);
        branch.setName("Branch");
        branch.setAvailability("V");
        branch.setDepartureTime(LocalTime.of(7, 0));
        Route expected = new Route();
        expected.setId(20L);
        expected.setName("Expected");
        expected.setBranch(branch);
        Route alternative = new Route();
        alternative.setId(21L);
        alternative.setName("Alternative");
        alternative.setBranch(branch);
        branch.setRoutes(List.of(expected, alternative));

        Dock origin = dock(1L, "Origin");
        Dock destination = dock(2L, "Destination");
        when(repository.findStarts(1L, LocalTime.of(8, 0), "V")).thenReturn(List.of(
                schedule(100L, expected, origin, LocalTime.of(8, 0)),
                schedule(110L, alternative, origin, LocalTime.of(8, 10))));
        when(repository.findEnds(anyList(), eq(2L))).thenReturn(List.of(
                schedule(101L, expected, destination, LocalTime.of(8, 45)),
                schedule(111L, alternative, destination, LocalTime.of(9, 0))));
        RouteNoBranchProjection expectedProjection = mock(RouteNoBranchProjection.class);
        when(expectedProjection.getId()).thenReturn(20L);
        RouteNoBranchProjection forcedProjection = mock(RouteNoBranchProjection.class);
        when(forcedProjection.getId()).thenReturn(21L);
        TripSearchController controller = new TripSearchController(repository, branchService);

        // Recorrido forzado: se devuelve ese recorrido con estado UNKNOWN.
        DailyOperationBasicProjection forced = operation(forcedProjection, OperationStatus.CONFIRMED);
        when(branchService.evaluateExpectedRoute(branch, date))
                .thenReturn(new BranchExpectedRouteDto(null, expectedProjection, forced, RouteStatus.OK));
        List<CombinedTripDto> trips = controller.findTrips(1L, 2L, "08:00", date);
        assertEquals(1, trips.size());
        assertEquals(21L, trips.getFirst().legs().getFirst().route().id());
        assertEquals(RouteStatus.UNKNOWN, trips.getFirst().legs().getFirst().status());

        // Operación cancelada: el ramal no aparece.
        DailyOperationBasicProjection cancelled = operation(null, OperationStatus.CANCELLED);
        when(branchService.evaluateExpectedRoute(branch, date))
                .thenReturn(new BranchExpectedRouteDto(null, expectedProjection, cancelled, RouteStatus.OK));
        assertEquals(List.of(), controller.findTrips(1L, 2L, "08:00", date));
    }

    private static DailyOperationBasicProjection operation(RouteNoBranchProjection forcedRoute, OperationStatus status) {
        DailyOperationBasicProjection operation = mock(DailyOperationBasicProjection.class);
        when(operation.getForcedRoute()).thenReturn(forcedRoute);
        when(operation.getForcedStatus()).thenReturn(status);
        return operation;
    }

    private static Schedule schedule(Long id, Route route, Dock dock, LocalTime time) {
        Schedule schedule = new Schedule();
        schedule.setId(id);
        schedule.setRoute(route);
        schedule.setDock(dock);
        schedule.setTime(time);
        return schedule;
    }

    private static Dock dock(Long id, String name) {
        Dock dock = new Dock();
        dock.setId(id);
        dock.setName(name);
        dock.setType(DockType.PUBLIC);
        dock.setLatitude(1.0);
        dock.setLongitude(2.0);
        return dock;
    }
}
