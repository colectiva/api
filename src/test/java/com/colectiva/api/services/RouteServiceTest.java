package com.colectiva.api.services;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.Stopover;
import com.colectiva.api.repositories.BranchRepository;
import com.colectiva.api.repositories.CompanyRepository;
import com.colectiva.api.repositories.RouteRepository;
import com.colectiva.api.repositories.ScheduleRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RouteServiceTest {
    private final RouteRepository routes = mock(RouteRepository.class);
    private final ScheduleRepository schedules = mock(ScheduleRepository.class);
    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final BranchRepository branches = mock(BranchRepository.class);
    private final RouteService service = new RouteService(routes, schedules, companies, branches);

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
