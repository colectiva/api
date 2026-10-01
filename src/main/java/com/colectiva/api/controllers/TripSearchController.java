package com.colectiva.api.controllers;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.dto.BranchExpectedRouteDto;
import com.colectiva.api.models.dto.TripDto;
import com.colectiva.api.models.projections.BranchProjection;
import com.colectiva.api.models.projections.ScheduleBasicProjection;
import com.colectiva.api.repositories.ScheduleRepository;
import com.colectiva.api.services.BranchService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.projection.ProjectionFactory;
import org.springframework.data.projection.SpelAwareProxyProjectionFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/next-trips")
@RequiredArgsConstructor
public class TripSearchController {

    private final ScheduleRepository scheduleRepository;
    private final BranchService branchService; // Inyectamos el servicio
    private final ProjectionFactory projectionFactory = new SpelAwareProxyProjectionFactory();

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<TripDto>> findTrips(
            @RequestParam Long origin,
            @RequestParam Long destination,
            @RequestParam String time,
            @RequestParam String weekday,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) { // Requerimos fecha exacta

        LocalTime parsedTime = LocalTime.parse(time);

        // 1. Obtener todos los cruces posibles (tu lógica original, sin proyectar aún)
        List<TripCandidate> rawTrips = getRawTrips(origin, destination, parsedTime, weekday);
        if (rawTrips.isEmpty()) return ResponseEntity.ok(Collections.emptyList());

        // 2. Agrupar los viajes candidatos por ID de Branch
        Map<Long, List<TripCandidate>> tripsByBranch = rawTrips.stream()
                .collect(Collectors.groupingBy(t -> t.start().getRoute().getBranch().getId()));

        List<TripDto> finalTrips = new ArrayList<>();

        // 3. Evaluar cada ramal y filtrar
        for (List<TripCandidate> branchTrips : tripsByBranch.values()) {
            Branch branch = branchTrips.getFirst().start().getRoute().getBranch();
            BranchExpectedRouteDto expectedRouteDto = branchService.evaluateExpectedRoute(branch, date);

            if (expectedRouteDto.getExpectedRoute() == null) continue;

            Long expectedRouteId = expectedRouteDto.getExpectedRoute().getId();

            Optional<TripCandidate> validTrip = branchTrips.stream()
                    .filter(t -> t.start().getRoute().getId().equals(expectedRouteId))
                    .findFirst();

            if (validTrip.isPresent()) {
                TripCandidate trip = validTrip.get();
                ScheduleBasicProjection pStart = projectionFactory.createProjection(ScheduleBasicProjection.class, trip.start());
                ScheduleBasicProjection pEnd = projectionFactory.createProjection(ScheduleBasicProjection.class, trip.end());

                // --- NUEVA LÓGICA: Buscar el original si ganó una alternativa ---
                TripDto.OriginalSchedule originalSchedule = null;

                Long originalRouteId = branch.getRoutes().stream()
                        .filter(r -> Boolean.TRUE.equals(r.getOriginal()))
                        .map(Route::getId)
                        .findFirst()
                        .orElse(null);

                // Si la ruta que ganó NO es la original, buscamos los horarios de la original
                if (originalRouteId != null && !originalRouteId.equals(expectedRouteId)) {
                    branchTrips.stream()
                            .filter(t -> t.start().getRoute().getId().equals(originalRouteId))
                            .findFirst()
                            .ifPresent(origTrip -> {
                                ScheduleBasicProjection pOrigStart = projectionFactory.createProjection(ScheduleBasicProjection.class, origTrip.start());
                                ScheduleBasicProjection pOrigEnd = projectionFactory.createProjection(ScheduleBasicProjection.class, origTrip.end());
                                // Necesitás usar un array de tamaño 1 o variables finales para usar dentro del ifPresent,
                                // o directamente sacarlo del ifPresent para asignar a la variable exterior. Lo hacemos así:
                            });
                }

                // Forma correcta para asignar fuera del lambda:
                if (originalRouteId != null && !originalRouteId.equals(expectedRouteId)) {
                    Optional<TripCandidate> origTripOpt = branchTrips.stream()
                            .filter(t -> t.start().getRoute().getId().equals(originalRouteId))
                            .findFirst();

                    if (origTripOpt.isPresent()) {
                        ScheduleBasicProjection pOrigStart = projectionFactory.createProjection(ScheduleBasicProjection.class, origTripOpt.get().start());
                        ScheduleBasicProjection pOrigEnd = projectionFactory.createProjection(ScheduleBasicProjection.class, origTripOpt.get().end());
                        originalSchedule = new TripDto.OriginalSchedule(pOrigStart, pOrigEnd);
                    }
                }

                var bp = projectionFactory.createProjection(BranchProjection.class, branch);

                finalTrips.add(new TripDto(
                        pStart,
                        pEnd,
                        expectedRouteDto.getExpectedRoute(),
                        expectedRouteDto.getStatus(),
                        expectedRouteDto.getOperation(),
                        originalSchedule,
                        bp
                ));
            }
        }

        // Ordenar por hora de salida final
        finalTrips.sort(Comparator.comparing(t -> t.getStart().getTime()));

        return ResponseEntity.ok(finalTrips);
    }

    // Aislamos tu lógica original de cruce en un método privado devolviendo las Entidades (para poder leer el branch)
    private List<TripCandidate> getRawTrips(Long origin, Long destination, LocalTime parsedTime, String weekday) {
        List<Schedule> starts = scheduleRepository.findStarts(origin, parsedTime, weekday);
        if (starts.isEmpty()) return Collections.emptyList();

        List<Long> routeIds = starts.stream().map(s -> s.getRoute().getId()).distinct().toList();
        List<Schedule> ends = scheduleRepository.findEnds(routeIds, destination);

        Map<Long, List<Schedule>> startsByRoute = starts.stream().collect(Collectors.groupingBy(s -> s.getRoute().getId()));
        Map<Long, List<Schedule>> endsByRoute = ends.stream().collect(Collectors.groupingBy(s -> s.getRoute().getId()));

        List<TripCandidate> candidates = new ArrayList<>();

        for (Long routeId : startsByRoute.keySet()) {
            if (!endsByRoute.containsKey(routeId)) continue;

            TripCandidate bestTrip = null;
            long minDuration = Long.MAX_VALUE;

            for (Schedule start : startsByRoute.get(routeId)) {
                for (Schedule end : endsByRoute.get(routeId)) {
                    if (end.getTime().isAfter(start.getTime())) {
                        long duration = Duration.between(start.getTime(), end.getTime()).getSeconds();
                        if (duration < minDuration) {
                            minDuration = duration;
                            bestTrip = new TripCandidate(start, end);
                        }
                    }
                }
            }
            if (bestTrip != null) candidates.add(bestTrip);
        }
        return candidates;
    }

    // Un record de Java 14+ super liviano para transportar el cruce
    private record TripCandidate(Schedule start, Schedule end) {}
}