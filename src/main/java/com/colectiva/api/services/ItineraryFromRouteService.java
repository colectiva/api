package com.colectiva.api.services;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.Stopover;
import com.colectiva.api.models.dto.CreatedItineraryDto;
import com.colectiva.api.repositories.ItineraryRepository;
import com.colectiva.api.repositories.RouteRepository;
import com.colectiva.api.repositories.ScheduleRepository;
import com.colectiva.api.repositories.StopoverRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ItineraryFromRouteService {
    private final RouteRepository routes;
    private final ScheduleRepository schedules;
    private final ItineraryRepository itineraries;
    private final StopoverRepository stopovers;

    @Transactional
    public CreatedItineraryDto create(Long routeId, boolean useBranchStartTime) {
        Route route = routes.findById(routeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ruta no encontrada"));
        List<Schedule> ordered = new ArrayList<>(schedules.findByRouteId(routeId));
        if (ordered.stream().anyMatch(schedule -> schedule.getTime() == null || schedule.getDock() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La ruta contiene horarios sin hora o muelle");
        }
        ordered.sort(Comparator.comparing(Schedule::getTime)
                .thenComparing(Schedule::getId, Comparator.nullsLast(Comparator.naturalOrder())));

        Dock startDock;
        LocalTime startTime;
        if (useBranchStartTime) {
            Branch branch = route.getBranch();
            if (branch == null || branch.getDepartureDock() == null || branch.getDepartureTime() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ramal no tiene muelle u hora de salida");
            }
            startDock = branch.getDepartureDock();
            startTime = branch.getDepartureTime();
            if (!ordered.isEmpty() && ordered.getFirst().getTime().isBefore(startTime)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Un horario de la ruta es anterior a la salida del ramal");
            }
            ordered.stream()
                    .filter(schedule -> schedule.getTime().equals(startTime)
                            && Objects.equals(schedule.getDock().getId(), startDock.getId()))
                    .findFirst()
                    .ifPresent(ordered::remove);
        } else {
            if (ordered.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La ruta no tiene horarios");
            }
            Schedule first = ordered.removeFirst();
            startDock = first.getDock();
            startTime = first.getTime();
        }
        if (ordered.stream().anyMatch(schedule -> Duration.between(startTime, schedule.getTime()).getNano() != 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Los horarios deben diferir del inicio en segundos enteros");
        }

        Itinerary itinerary = new Itinerary();
        itinerary.setName(route.getName());
        itinerary.setDescription(route.getDescription());
        itinerary.setDock(startDock);
        itinerary = itineraries.save(itinerary);

        List<CreatedItineraryDto.CreatedStopoverDto> createdStopovers = new ArrayList<>();
        for (Schedule schedule : ordered) {
            Stopover stopover = new Stopover();
            stopover.setItinerary(itinerary);
            stopover.setDock(schedule.getDock());
            stopover.setDistance(Math.toIntExact(ChronoUnit.SECONDS.between(startTime, schedule.getTime())));
            stopover = stopovers.save(stopover);
            createdStopovers.add(new CreatedItineraryDto.CreatedStopoverDto(
                    stopover.getId(), stopover.getDock().getId(), stopover.getDistance()));
        }
        return new CreatedItineraryDto(itinerary.getId(), itinerary.getName(), itinerary.getDescription(),
                startDock.getId(), createdStopovers);
    }
}
