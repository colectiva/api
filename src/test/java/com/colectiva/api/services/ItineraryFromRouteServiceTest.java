package com.colectiva.api.services;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.Stopover;
import com.colectiva.api.repositories.ItineraryRepository;
import com.colectiva.api.repositories.RouteRepository;
import com.colectiva.api.repositories.ScheduleRepository;
import com.colectiva.api.repositories.StopoverRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ItineraryFromRouteServiceTest {
    private final RouteRepository routes = mock(RouteRepository.class);
    private final ScheduleRepository schedules = mock(ScheduleRepository.class);
    private final ItineraryRepository itineraries = mock(ItineraryRepository.class);
    private final StopoverRepository stopovers = mock(StopoverRepository.class);
    private final ItineraryFromRouteService service =
            new ItineraryFromRouteService(routes, schedules, itineraries, stopovers);

    @Test
    void usesBranchDepartureAndPreservesExistingRouteAssociation() {
        Route route = route();
        Itinerary existing = new Itinerary();
        route.setItinerary(existing);
        when(routes.findById(5L)).thenReturn(Optional.of(route));
        when(schedules.findByRouteId(5L)).thenReturn(List.of(
                schedule(3, 13, 10, 55), schedule(1, 11, 10, 20), schedule(2, 12, 10, 30)));
        saveEntities();

        var result = service.create(5L, true);

        assertEquals(10L, result.dockId());
        assertEquals("Ruta", result.name());
        assertEquals(List.of(1200, 1800, 3300), result.stopovers().stream().map(s -> s.distance()).toList());
        assertEquals(List.of(11L, 12L, 13L), result.stopovers().stream().map(s -> s.dockId()).toList());
        assertSame(existing, route.getItinerary());
        verify(routes, never()).save(any());
        ArgumentCaptor<Stopover> captured = ArgumentCaptor.forClass(Stopover.class);
        verify(stopovers, times(3)).save(captured.capture());
        assertTrue(captured.getAllValues().stream().allMatch(s -> s.getItinerary().getId().equals(50L)));
    }

    @Test
    void usesEarliestScheduleAsOrigin() {
        when(routes.findById(5L)).thenReturn(Optional.of(route()));
        when(schedules.findByRouteId(5L)).thenReturn(List.of(
                schedule(3, 13, 10, 55), schedule(1, 11, 10, 20), schedule(2, 12, 10, 30)));
        saveEntities();

        var result = service.create(5L, false);

        assertEquals(11L, result.dockId());
        assertEquals(List.of(600, 2100), result.stopovers().stream().map(s -> s.distance()).toList());
        assertEquals(List.of(12L, 13L), result.stopovers().stream().map(s -> s.dockId()).toList());
    }

    @Test
    void avoidsDuplicatingOriginScheduleAndKeepsOtherSameTimeStops() {
        when(routes.findById(5L)).thenReturn(Optional.of(route()));
        when(schedules.findByRouteId(5L)).thenReturn(List.of(
                schedule(2, 10, 10, 0), schedule(1, 11, 10, 0), schedule(3, 12, 10, 5)));
        saveEntities();

        var result = service.create(5L, true);

        assertEquals(List.of(11L, 12L), result.stopovers().stream().map(s -> s.dockId()).toList());
        assertEquals(List.of(0, 300), result.stopovers().stream().map(s -> s.distance()).toList());
    }

    @Test
    void emptySchedulesAllowBranchOriginButNotScheduleOrigin() {
        when(routes.findById(5L)).thenReturn(Optional.of(route()));
        when(schedules.findByRouteId(5L)).thenReturn(List.of());
        saveEntities();

        assertTrue(service.create(5L, true).stopovers().isEmpty());
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.create(5L, false));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(itineraries, times(1)).save(any());
    }

    @Test
    void rejectsSchedulesBeforeBranchDepartureWithoutPersisting() {
        when(routes.findById(5L)).thenReturn(Optional.of(route()));
        when(schedules.findByRouteId(5L)).thenReturn(List.of(schedule(1, 11, 9, 59)));

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.create(5L, true)).getStatusCode());
        verifyNoInteractions(itineraries, stopovers);
    }

    @Test
    void rejectsMissingRouteOrInvalidSchedule() {
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class, () -> service.create(5L, true)).getStatusCode());
        when(routes.findById(5L)).thenReturn(Optional.of(route()));
        Schedule invalid = schedule(1, 11, 10, 20);
        invalid.setDock(null);
        when(schedules.findByRouteId(5L)).thenReturn(List.of(invalid));
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.create(5L, false)).getStatusCode());
        verifyNoInteractions(itineraries, stopovers);
    }

    @Test
    void rejectsOffsetsThatCannotBeRepresentedAsWholeSeconds() {
        when(routes.findById(5L)).thenReturn(Optional.of(route()));
        Schedule fractional = schedule(1, 11, 10, 20);
        fractional.setTime(LocalTime.of(10, 20, 0, 500_000_000));
        when(schedules.findByRouteId(5L)).thenReturn(List.of(fractional));

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.create(5L, true)).getStatusCode());
        verifyNoInteractions(itineraries, stopovers);
    }

    @Test
    void rejectsMissingBranchDepartureWhenUsingBranchOrigin() {
        Route route = route();
        route.getBranch().setDepartureDock(null);
        when(routes.findById(5L)).thenReturn(Optional.of(route));
        when(schedules.findByRouteId(5L)).thenReturn(List.of());

        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.create(5L, true)).getStatusCode());
        verifyNoInteractions(itineraries, stopovers);
    }

    private void saveEntities() {
        when(itineraries.save(any(Itinerary.class))).thenAnswer(invocation -> {
            Itinerary itinerary = invocation.getArgument(0);
            itinerary.setId(50L);
            return itinerary;
        });
        when(stopovers.save(any(Stopover.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static Route route() {
        Branch branch = new Branch();
        branch.setDepartureDock(dock(10));
        branch.setDepartureTime(LocalTime.of(10, 0));
        Route route = new Route();
        route.setName("Ruta");
        route.setDescription("Descripción");
        route.setBranch(branch);
        return route;
    }

    private static Schedule schedule(long id, long dockId, int hour, int minute) {
        Schedule schedule = new Schedule();
        schedule.setId(id);
        schedule.setDock(dock(dockId));
        schedule.setTime(LocalTime.of(hour, minute));
        return schedule;
    }

    private static Dock dock(long id) {
        Dock dock = new Dock();
        dock.setId(id);
        return dock;
    }
}
