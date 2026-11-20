package com.colectiva.api.services;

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
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.repositories.ScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class CombinedTripServiceTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 6);
    private static final LocalTime TIME = LocalTime.of(8, 0);

    private final ScheduleRepository schedules = mock(ScheduleRepository.class);
    private final DockRepository docks = mock(DockRepository.class);
    private final BranchService branches = mock(BranchService.class);
    private final CombinedTripService service = new CombinedTripService(schedules, docks, branches);
    private final List<Schedule> data = new ArrayList<>();
    private long scheduleId = 1;

    @BeforeEach
    void setUp() {
        when(docks.existsById(anyLong())).thenReturn(true);
        when(schedules.findForTripPlanning(TIME, "V")).thenReturn(data);
    }

    @Test
    void findsDirectAndTwoTransferTripsOrderedByArrival() {
        Dock a = dock(1, DockType.PRIVATE);
        Dock b = dock(2, DockType.PUBLIC);
        Dock c = dock(3, DockType.COMMUNITY);
        Dock d = dock(4, DockType.PRIVATE);
        route(1, a, "08:00", b, "08:30");
        route(2, b, "08:40", c, "09:00");
        route(3, c, "09:10", d, "09:30");
        route(4, a, "08:05", d, "10:00");

        List<CombinedTripDto> trips = search(1, 4, 10, 2, 20);

        assertEquals(2, trips.size());
        assertEquals(2, trips.get(0).transfers());
        assertEquals(LocalTime.of(9, 30), trips.get(0).arrivalTime());
        assertEquals(90, trips.get(0).durationMinutes());
        assertEquals(List.of(1L, 2L, 3L), trips.get(0).legs().stream()
                .map(leg -> leg.route().id()).toList());
        assertEquals(0, trips.get(1).transfers());
    }

    @Test
    void deduplicatesTransfersAtSharedDocksBeforeApplyingLimit() {
        Dock origin = dock(1, DockType.PUBLIC);
        Dock early = dock(2, DockType.PUBLIC);
        Dock late = dock(3, DockType.COMMUNITY);
        Dock destination = dock(4, DockType.PUBLIC);
        route(20, origin, "08:00", late, "08:30");
        Route first = data.getFirst().getRoute();
        addSchedule(first, early, "08:10");
        route(24, late, "08:45", destination, "09:00");
        Route second = data.getLast().getRoute();
        addSchedule(second, early, "08:25");
        route(26, origin, "08:05", destination, "09:10");

        List<CombinedTripDto> trips = search(1, 4, 10, 2, 2);

        assertEquals(2, trips.size());
        assertEquals(List.of(20L, 24L), trips.getFirst().legs().stream()
                .map(leg -> leg.route().id()).toList());
        assertEquals(2L, trips.getFirst().legs().getFirst().end().dock().id());
        assertEquals(LocalTime.of(8, 10), trips.getFirst().legs().getFirst().end().time());
        assertEquals(26L, trips.getLast().legs().getFirst().route().id());
    }

    @Test
    void selectsFirstFeasibleTransferInsteadOfFirstCommonDock() {
        Dock origin = dock(1, DockType.PUBLIC);
        Dock early = dock(2, DockType.PUBLIC);
        Dock late = dock(3, DockType.PUBLIC);
        Dock destination = dock(4, DockType.PUBLIC);
        route(20, origin, "08:00", late, "08:30");
        addSchedule(data.getFirst().getRoute(), early, "08:10");
        route(24, late, "08:40", destination, "09:00");
        addSchedule(data.getLast().getRoute(), early, "08:19");

        List<CombinedTripDto> trips = search(1, 4, 10, 2, 20);
        assertEquals(1, trips.size());
        assertEquals(3L, trips.getFirst().legs().getFirst().end().dock().id());
    }

    @Test
    void choosesEarliestFeasibleTransfersAcrossWholeThreeLegJourney() {
        Dock origin = dock(1, DockType.PUBLIC);
        Dock firstEarly = dock(2, DockType.PUBLIC);
        Dock firstLate = dock(3, DockType.PUBLIC);
        Dock secondEarly = dock(4, DockType.PUBLIC);
        Dock secondLate = dock(5, DockType.PUBLIC);
        Dock destination = dock(6, DockType.PUBLIC);
        route(20, origin, "08:00", firstLate, "08:30");
        addSchedule(data.getFirst().getRoute(), firstEarly, "08:10");
        route(24, firstLate, "08:45", secondLate, "09:10");
        Route middle = data.getLast().getRoute();
        addSchedule(middle, firstEarly, "08:25");
        addSchedule(middle, secondEarly, "09:00");
        route(26, secondLate, "09:25", destination, "09:40");
        addSchedule(data.getLast().getRoute(), secondEarly, "09:15");

        List<CombinedTripDto> trips = search(1, 6, 10, 2, 20);

        assertEquals(1, trips.size());
        assertEquals(List.of(2L, 4L), trips.getFirst().legs().stream()
                .limit(2).map(leg -> leg.end().dock().id()).toList());
    }

    @Test
    void preservesDifferentOriginAndDestinationPassesAndDifferentRouteSequences() {
        Dock origin = dock(1, DockType.PUBLIC);
        Dock transfer = dock(2, DockType.PUBLIC);
        Dock destination = dock(3, DockType.PUBLIC);
        route(20, origin, "08:00", transfer, "08:30");
        Route first = data.getFirst().getRoute();
        addSchedule(first, origin, "08:05");
        route(24, transfer, "08:40", destination, "09:00");
        Route second = data.getLast().getRoute();
        addSchedule(second, destination, "09:30");
        route(26, transfer, "08:45", destination, "09:10");

        List<CombinedTripDto> trips = search(1, 3, 10, 2, 20);

        assertEquals(6, trips.size());
        assertEquals(List.of(
                LocalTime.of(9, 0), LocalTime.of(9, 0),
                LocalTime.of(9, 10), LocalTime.of(9, 10),
                LocalTime.of(9, 30), LocalTime.of(9, 30)),
                trips.stream().map(CombinedTripDto::arrivalTime).toList());
    }

    @Test
    void equalTransferTimesAreResolvedDeterministically() {
        Dock origin = dock(1, DockType.PUBLIC);
        Dock first = dock(2, DockType.PUBLIC);
        Dock second = dock(3, DockType.PUBLIC);
        Dock destination = dock(4, DockType.PUBLIC);
        route(20, origin, "08:00", first, "08:30");
        addSchedule(data.getFirst().getRoute(), second, "08:30");
        route(24, first, "08:40", destination, "09:00");
        addSchedule(data.getLast().getRoute(), second, "08:40");

        List<CombinedTripDto> trips = search(1, 4, 10, 2, 20);
        assertEquals(1, trips.size());
        assertEquals(2L, trips.getFirst().legs().getFirst().end().dock().id());
    }

    @Test
    void respectsTransferMarginAndDoesNotUseDeparturesBeforeArrival() {
        Dock a = dock(1, DockType.PUBLIC);
        Dock b = dock(2, DockType.PUBLIC);
        Dock c = dock(3, DockType.PUBLIC);
        route(1, a, "08:00", b, "08:30");
        route(2, b, "08:29", c, "09:00");
        route(3, b, "08:39", c, "09:01");
        route(4, b, "08:40", c, "09:02");

        List<CombinedTripDto> trips = search(1, 3, 10, 2, 20);

        assertEquals(1, trips.size());
        assertEquals(4L, trips.getFirst().legs().getLast().route().id());
        assertEquals(2, search(1, 3, 9, 2, 20).size());
    }

    @Test
    void onlyAllowsPublicOrCommunityTransferDocks() {
        Dock a = dock(1, DockType.PRIVATE);
        Dock b = dock(2, DockType.PRIVATE);
        Dock c = dock(3, DockType.PUBLIC);
        route(1, a, "08:00", b, "08:30");
        route(2, b, "08:40", c, "09:00");
        assertTrue(search(1, 3, 10, 2, 20).isEmpty());

        b.setType(DockType.COMMUNITY);
        assertEquals(1, search(1, 3, 10, 2, 20).size());
        b.setType(null);
        assertTrue(search(1, 3, 10, 2, 20).isEmpty());
    }

    @Test
    void excludesCancelledServicesAndFlagsDelayedConnections() {
        Dock a = dock(1, DockType.PUBLIC);
        Dock b = dock(2, DockType.PUBLIC);
        Dock c = dock(3, DockType.PUBLIC);
        Branch first = route(1, a, "08:00", b, "08:30");
        Branch cancelled = route(2, b, "08:40", c, "09:00");
        route(3, b, "08:50", c, "09:10");
        operation(first, 1, OperationStatus.DELAYED, null);
        operation(cancelled, 2, OperationStatus.CANCELLED, null);

        List<CombinedTripDto> trips = search(1, 3, 10, 2, 20);
        assertEquals(1, trips.size());
        assertTrue(trips.getFirst().connectionUncertain());
        assertEquals(OperationStatus.DELAYED, trips.getFirst().legs().getFirst().operation().forcedStatus());
        assertEquals(3L, trips.getFirst().legs().getLast().route().id());
    }

    @Test
    void usesForcedRouteAndDoesNotAssignAnotherRoutesTideStatus() {
        Dock a = dock(1, DockType.PUBLIC);
        Dock b = dock(2, DockType.PUBLIC);
        Branch branch = route(1, a, "08:00", b, "08:30");
        Route alternative = new Route();
        alternative.setId(2L);
        alternative.setBranch(branch);
        addSchedule(alternative, a, "08:10");
        addSchedule(alternative, b, "08:40");
        operation(branch, 1, OperationStatus.CONFIRMED, 2L);

        List<CombinedTripDto> trips = search(1, 2, 10, 2, 20);
        assertEquals(1, trips.size());
        assertEquals(2L, trips.getFirst().legs().getFirst().route().id());
        assertEquals(RouteStatus.UNKNOWN, trips.getFirst().legs().getFirst().status());
    }

    @Test
    void usesExpectedRouteAndCachesEvaluationPerBranch() {
        Dock a = dock(1, DockType.PUBLIC);
        Dock b = dock(2, DockType.PUBLIC);
        Branch branch = route(1, a, "08:00", b, "08:30");
        Route alternative = new Route();
        alternative.setId(2L);
        alternative.setBranch(branch);
        addSchedule(alternative, a, "08:10");
        addSchedule(alternative, b, "08:40");

        List<CombinedTripDto> trips = search(1, 2, 10, 2, 20);
        assertEquals(1, trips.size());
        assertEquals(1L, trips.getFirst().legs().getFirst().route().id());
        verify(branches, times(1)).evaluateExpectedRoute(branch, DATE);
        verify(schedules).findForTripPlanning(TIME, "V");
    }

    @Test
    void doesNotEvaluateBranchesThatCannotBeReached() {
        Dock a = dock(1, DockType.PUBLIC);
        Dock b = dock(2, DockType.PUBLIC);
        Dock other = dock(3, DockType.PUBLIC);
        route(1, a, "08:00", b, "08:30");
        Branch unreachable = route(2, other, "08:10", b, "08:40");

        assertEquals(1, search(1, 2, 10, 2, 20).size());
        verify(branches, never()).evaluateExpectedRoute(unreachable, DATE);
    }

    @Test
    void honorsMaximumTransfersAndResultLimit() {
        Dock a = dock(1, DockType.PUBLIC);
        Dock b = dock(2, DockType.PUBLIC);
        Dock c = dock(3, DockType.PUBLIC);
        route(1, a, "08:00", b, "08:30");
        route(2, b, "08:40", c, "09:00");
        route(3, a, "08:15", c, "10:00");
        assertEquals(1, search(1, 3, 10, 0, 20).size());
        assertEquals(0, search(1, 3, 10, 0, 20).getFirst().transfers());
        assertEquals(LocalTime.of(9, 0), search(1, 3, 10, 2, 1).getFirst().arrivalTime());
    }

    @Test
    void doesNotTravelBackwards() {
        Dock a = dock(1, DockType.PUBLIC);
        Dock b = dock(2, DockType.PUBLIC);
        Dock c = dock(3, DockType.PUBLIC);
        Branch branch = route(1, a, "08:00", b, "08:30");
        Route sameBranch = new Route();
        sameBranch.setId(1L);
        sameBranch.setBranch(branch);
        addSchedule(sameBranch, c, "08:20");
        assertTrue(search(2, 3, 0, 2, 20).isEmpty());
    }

    @Test
    void sortsEqualArrivalsByFewerTransfersAndFlagsOnlyDelaysBeforeATransfer() {
        Dock a = dock(1, DockType.PUBLIC);
        Dock b = dock(2, DockType.PUBLIC);
        Dock c = dock(3, DockType.PUBLIC);
        route(1, a, "08:00", b, "08:30");
        Branch last = route(2, b, "08:40", c, "09:00");
        route(3, a, "08:15", c, "09:00");
        operation(last, 2, OperationStatus.DELAYED, null);

        List<CombinedTripDto> trips = search(1, 3, 10, 2, 20);
        assertEquals(2, trips.size());
        assertEquals(0, trips.getFirst().transfers());
        assertEquals(1, trips.getLast().transfers());
        assertFalse(trips.getLast().connectionUncertain());
        assertEquals(OperationStatus.DELAYED, trips.getLast().legs().getLast().operation().forcedStatus());
    }

    @Test
    void derivesEveryWeekdayFromTheDate() {
        LocalDate monday = LocalDate.of(2026, 11, 2);
        String[] days = {"L", "M", "X", "J", "V", "S", "D"};
        for (int i = 0; i < days.length; i++) {
            LocalDate date = monday.plusDays(i);
            service.findTrips(1L, 2L, TIME, date, 10, 2, 20);
            verify(schedules).findForTripPlanning(TIME, days[i]);
        }
    }

    @Test
    void rejectsInvalidInputAndMissingDocks() {
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> search(1, 1, 10, 2, 20)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> search(1, 2, -1, 2, 20)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> search(1, 2, 10, 4, 20)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> search(1, 2, 10, 2, 101)).getStatusCode());
        when(docks.existsById(2L)).thenReturn(false);
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ResponseStatusException.class,
                () -> search(1, 2, 10, 2, 20)).getStatusCode());
    }

    @Test
    void acceptsThreeTransfersAndEnforcesSearchBoundaries() {
        Dock a = dock(1, DockType.PUBLIC);
        Dock b = dock(2, DockType.PUBLIC);
        Dock c = dock(3, DockType.PUBLIC);
        Dock d = dock(4, DockType.PUBLIC);
        Dock e = dock(5, DockType.PUBLIC);
        route(1, a, "08:00", b, "08:10");
        route(2, b, "08:10", c, "08:20");
        route(3, c, "08:20", d, "08:30");
        route(4, d, "08:30", e, "08:40");

        assertTrue(search(1, 5, 0, 2, 100).isEmpty());
        assertEquals(3, search(1, 5, 0, 3, 100).getFirst().transfers());
        assertTrue(search(1, 5, 180, 3, 1).isEmpty());
        for (int minutes : new int[]{-1, 181}) {
            assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                    () -> search(1, 5, minutes, 3, 1)).getStatusCode());
        }
        for (int limit : new int[]{0, 101}) {
            assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                    () -> search(1, 5, 0, 3, limit)).getStatusCode());
        }
        assertThrows(ResponseStatusException.class, () -> search(1, 5, 0, -1, 1));
        assertThrows(ResponseStatusException.class, () -> search(1, 5, 0, 4, 1));
    }

    private List<CombinedTripDto> search(long origin, long destination, int minutes, int transfers, int limit) {
        return service.findTrips(origin, destination, TIME, DATE, minutes, transfers, limit);
    }

    private Dock dock(long id, DockType type) {
        Dock dock = new Dock();
        dock.setId(id);
        dock.setType(type);
        return dock;
    }

    private Branch route(long id, Dock start, String startTime, Dock end, String endTime) {
        Branch branch = new Branch();
        branch.setId(id);
        Route route = new Route();
        route.setId(id);
        route.setBranch(branch);
        addSchedule(route, start, startTime);
        addSchedule(route, end, endTime);
        operation(branch, id, null, null);
        return branch;
    }

    private void addSchedule(Route route, Dock dock, String time) {
        Schedule schedule = new Schedule();
        schedule.setId(scheduleId++);
        schedule.setRoute(route);
        schedule.setDock(dock);
        schedule.setTime(LocalTime.parse(time));
        data.add(schedule);
    }

    private void operation(Branch branch, long expectedId, OperationStatus status, Long forcedId) {
        RouteNoBranchProjection expected = mock(RouteNoBranchProjection.class);
        when(expected.getId()).thenReturn(expectedId);
        DailyOperationBasicProjection operation = null;
        if (status != null || forcedId != null) {
            operation = mock(DailyOperationBasicProjection.class);
            when(operation.getForcedStatus()).thenReturn(status);
            if (forcedId != null) {
                RouteNoBranchProjection forced = mock(RouteNoBranchProjection.class);
                when(forced.getId()).thenReturn(forcedId);
                when(operation.getForcedRoute()).thenReturn(forced);
            }
        }
        when(branches.evaluateExpectedRoute(eq(branch), any()))
                .thenReturn(new BranchExpectedRouteDto(null, expected, operation, RouteStatus.OK));
    }
}
