package com.colectiva.api.controllers;

import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.projections.ScheduleBasicProjection;
import com.colectiva.api.repositories.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.data.projection.ProjectionFactory;
import org.springframework.data.projection.SpelAwareProxyProjectionFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/next-trips")
@RequiredArgsConstructor
public class TripSearchController {

    private final ScheduleRepository scheduleRepository;
    private final ProjectionFactory projectionFactory = new SpelAwareProxyProjectionFactory();

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, ScheduleBasicProjection>>> searchTrips(
            @RequestParam Long origin,
            @RequestParam Long destination,
            @RequestParam String time,
            @RequestParam String weekday) {

        LocalTime parsedTime = LocalTime.parse(time);

        // 1. Traer salidas
        List<Schedule> starts = scheduleRepository.findStarts(origin, parsedTime, weekday);
        if (starts.isEmpty()) return ResponseEntity.ok(Collections.emptyList());

        List<Long> routeIds = starts.stream().map(s -> s.getRoute().getId()).distinct().toList();

        // 2. Traer llegadas
        List<Schedule> ends = scheduleRepository.findEnds(routeIds, destination);

        // Agrupar por ID de ruta para procesar rápido
        Map<Long, List<Schedule>> startsByRoute = starts.stream().collect(Collectors.groupingBy(s -> s.getRoute().getId()));
        Map<Long, List<Schedule>> endsByRoute = ends.stream().collect(Collectors.groupingBy(s -> s.getRoute().getId()));

        List<Map<String, ScheduleBasicProjection>> trips = new ArrayList<>();

        // 3. Cruzar datos y buscar el más corto
        for (Long routeId : startsByRoute.keySet()) {
            if (!endsByRoute.containsKey(routeId)) continue;

            Map<String, ScheduleBasicProjection> bestTrip = null;
            long minDuration = Long.MAX_VALUE;

            for (Schedule start : startsByRoute.get(routeId)) {
                for (Schedule end : endsByRoute.get(routeId)) {
                    if (end.getTime().isAfter(start.getTime())) {
                        long duration = Duration.between(start.getTime(), end.getTime()).getSeconds();
                        if (duration < minDuration) {
                            minDuration = duration;
                            ScheduleBasicProjection pStart = projectionFactory.createProjection(ScheduleBasicProjection.class, start);
                            ScheduleBasicProjection pEnd = projectionFactory.createProjection(ScheduleBasicProjection.class, end);

                            bestTrip = Map.of("start", pStart, "end", pEnd);
                        }
                    }
                }
            }
            if (bestTrip != null) trips.add(bestTrip);
        }

        // Ordenar por hora de salida
        trips.sort(Comparator.comparing(t -> t.get("start").getTime()));

        return ResponseEntity.ok(trips);
    }
}