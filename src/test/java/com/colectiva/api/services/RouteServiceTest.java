package com.colectiva.api.services;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.Stopover;
import com.colectiva.api.models.dto.CreateRouteWithoutItineraryRequest;
import com.colectiva.api.repositories.BranchRepository;
import com.colectiva.api.repositories.CompanyRepository;
import com.colectiva.api.repositories.RouteRepository;
import com.colectiva.api.repositories.ScheduleRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RouteServiceTest {
    private final RouteRepository routes = mock(RouteRepository.class);
    private final ScheduleRepository schedules = mock(ScheduleRepository.class);
    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final BranchRepository branches = mock(BranchRepository.class);
    private final RouteService service = new RouteService(routes, schedules, companies, branches);

    @Test
    void createsRouteWithoutItineraryOrSchedules() {
        Branch branch = new Branch();
        branch.setId(20L);
        when(branches.findById(20L)).thenReturn(Optional.of(branch));
        when(routes.save(any(Route.class))).thenAnswer(invocation -> {
            Route saved = invocation.getArgument(0);
            saved.setId(8L);
            return saved;
        });

        var result = service.createWithoutItinerary(
                new CreateRouteWithoutItineraryRequest("Route", "Description", 20L, true));

        ArgumentCaptor<Route> captor = ArgumentCaptor.forClass(Route.class);
        verify(routes).save(captor.capture());
        assertNull(captor.getValue().getItinerary());
        assertSame(branch, captor.getValue().getBranch());
        assertEquals(8L, result.id());
        assertEquals(20L, result.branchId());
        assertEquals(true, result.original());
        verifyNoInteractions(schedules);
    }

    @Test
    void missingBranchOrRequiredFieldsCannotCreateRoute() {
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.createWithoutItinerary(new CreateRouteWithoutItineraryRequest("Route", "d", 20L, false)));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.createWithoutItinerary(new CreateRouteWithoutItineraryRequest(" ", "d", 20L, false)));
        verify(routes, never()).save(any());
        verifyNoInteractions(schedules);
    }

    @Test
    void defaultsOriginalToFalseWhenOmitted() {
        Branch branch = new Branch();
        branch.setId(20L);
        when(branches.findById(20L)).thenReturn(Optional.of(branch));
        when(routes.save(any(Route.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.createWithoutItinerary(
                new CreateRouteWithoutItineraryRequest("Route", "Description", 20L, null));

        assertEquals(false, result.original());
    }

    @Test
    void generatesStartAndStopSchedulesFromItineraryOffsets() {
        Branch branch = new Branch();
        branch.setId(20L);
        Itinerary itinerary = new Itinerary();
        Dock startDock = dock(10L);
        Dock stopDock = dock(11L);
        itinerary.setDock(startDock);
        Stopover stopover = new Stopover();
        stopover.setDock(stopDock);
        stopover.setDistance(900);
        itinerary.setStopovers(List.of(stopover));
        when(branches.findById(20L)).thenReturn(Optional.of(branch));
        when(routes.save(any(Route.class))).thenAnswer(invocation -> {
            Route saved = invocation.getArgument(0);
            saved.setId(8L);
            return saved;
        });
        when(schedules.findByRouteIdOrderByIdAsc(8L)).thenReturn(List.of());

        Route result = service.generateFromItinerary(itinerary, LocalTime.of(9, 0),
                "Route", "Description", 20L, true);

        ArgumentCaptor<Schedule> captor = ArgumentCaptor.forClass(Schedule.class);
        verify(schedules, times(2)).save(captor.capture());
        assertEquals(List.of(startDock, stopDock), captor.getAllValues().stream().map(Schedule::getDock).toList());
        assertEquals(List.of(LocalTime.of(9, 0), LocalTime.of(9, 15)),
                captor.getAllValues().stream().map(Schedule::getTime).toList());
        assertSame(branch, result.getBranch());
        assertSame(itinerary, result.getItinerary());
        assertEquals(true, result.getOriginal());
    }

    @Test
    void missingRouteOrBranchDoesNotCreateSchedules() {
        assertThrows(IllegalArgumentException.class,
                () -> service.updateFromItinerary(8L, new Itinerary(), LocalTime.NOON, "n", "d", 20L, true));
        assertThrows(IllegalArgumentException.class,
                () -> service.generateFromItinerary(new Itinerary(), LocalTime.NOON, "n", "d", 20L, true));
        verifyNoInteractions(schedules);
        verify(routes, never()).save(any());
    }

    @Test
    void updateCreatesAdditionalSchedulesWhenItineraryGrows() {
        Route route = new Route();
        route.setId(8L);
        Branch branch = new Branch();
        Schedule existing = schedule(1L);
        Itinerary itinerary = new Itinerary();
        itinerary.setDock(dock(10L));
        Stopover stopover = new Stopover();
        stopover.setDock(dock(11L));
        stopover.setDistance(600);
        itinerary.setStopovers(List.of(stopover));
        when(routes.findById(8L)).thenReturn(Optional.of(route));
        when(branches.findById(20L)).thenReturn(Optional.of(branch));
        when(routes.save(route)).thenReturn(route);
        when(schedules.findByRouteIdOrderByIdAsc(8L)).thenReturn(List.of(existing));

        service.updateFromItinerary(8L, itinerary, LocalTime.of(9, 0), "n", "d", 20L, false);

        assertEquals(LocalTime.of(9, 0), existing.getTime());
        ArgumentCaptor<Schedule> captor = ArgumentCaptor.forClass(Schedule.class);
        verify(schedules).save(captor.capture());
        assertEquals(LocalTime.of(9, 10), captor.getValue().getTime());
        assertSame(stopover.getDock(), captor.getValue().getDock());
        assertSame(route, captor.getValue().getRoute());
        verify(schedules, never()).deleteAll(any());
    }

    @Test
    void updatesExistingRouteAndSynchronizesItsSchedulesWithoutAddingDuplicates() {
        Route route = new Route();
        route.setId(8L);
        Schedule start = schedule(1L);
        Schedule stop = schedule(2L);
        Schedule obsolete = schedule(3L);
        Dock startDock = dock(10L);
        Dock stopDock = dock(11L);
        Itinerary itinerary = new Itinerary();
        itinerary.setDock(startDock);
        Stopover stopover = new Stopover();
        stopover.setDock(stopDock);
        stopover.setDistance(900);
        itinerary.setStopovers(List.of(stopover));
        Branch branch = new Branch();
        branch.setId(20L);

        when(routes.findById(8L)).thenReturn(Optional.of(route));
        when(branches.findById(20L)).thenReturn(Optional.of(branch));
        when(routes.save(route)).thenReturn(route);
        when(schedules.findByRouteIdOrderByIdAsc(8L)).thenReturn(List.of(start, stop, obsolete));

        Route updated = service.updateFromItinerary(
                8L, itinerary, LocalTime.of(9, 0), "Updated", "Description", 20L, false);

        assertSame(route, updated);
        assertEquals(8L, updated.getId());
        assertEquals("Updated", updated.getName());
        assertSame(branch, updated.getBranch());
        assertSame(itinerary, updated.getItinerary());
        assertSame(startDock, start.getDock());
        assertEquals(LocalTime.of(9, 0), start.getTime());
        assertSame(stopDock, stop.getDock());
        assertEquals(LocalTime.of(9, 15), stop.getTime());
        verify(schedules, never()).save(any(Schedule.class));
        verify(schedules).deleteAll(List.of(obsolete));
    }

    private static Schedule schedule(long id) {
        Schedule schedule = new Schedule();
        schedule.setId(id);
        return schedule;
    }

    private static Dock dock(long id) {
        Dock dock = new Dock();
        dock.setId(id);
        return dock;
    }
}
