package com.colectiva.api.controllers;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Company;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.dto.BranchExpectedRouteDto;
import com.colectiva.api.models.dto.CombinedTripDto;
import com.colectiva.api.models.projections.DailyOperationBasicProjection;
import com.colectiva.api.repositories.ScheduleRepository;
import com.colectiva.api.services.BranchService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/next-trips")
@RequiredArgsConstructor
public class TripSearchController {

    private final ScheduleRepository scheduleRepository;
    private final BranchService branchService;

    @GetMapping
    @Transactional(readOnly = true)
    public List<CombinedTripDto> findTrips(
            @RequestParam Long origin,
            @RequestParam Long destination,
            @RequestParam String time,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) { // Requerimos fecha exacta

        LocalTime parsedTime;
        try {
            parsedTime = LocalTime.parse(time);
        } catch (DateTimeParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid time", e);
        }
        String weekday = switch (date.getDayOfWeek()) {
            case MONDAY -> "L";
            case TUESDAY -> "M";
            case WEDNESDAY -> "X";
            case THURSDAY -> "J";
            case FRIDAY -> "V";
            case SATURDAY -> "S";
            case SUNDAY -> "D";
        };
        // 1. Obtener todos los cruces posibles (tu lógica original, sin proyectar aún)
        List<TripCandidate> rawTrips = getRawTrips(origin, destination, parsedTime, weekday);
        if (rawTrips.isEmpty()) return Collections.emptyList();

        // 2. Agrupar los viajes candidatos por ID de Branch
        Map<Long, List<TripCandidate>> tripsByBranch = rawTrips.stream()
                .collect(Collectors.groupingBy(t -> t.start().getRoute().getBranch().getId()));

        List<CombinedTripDto> finalTrips = new ArrayList<>();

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
                finalTrips.add(toCombinedTrip(trip, branch, expectedRouteDto));
            }
        }

        // Ordenar por hora de salida final
        finalTrips.sort(Comparator.comparing(CombinedTripDto::departureTime));

        return finalTrips;
    }

    private CombinedTripDto toCombinedTrip(
            TripCandidate trip, Branch branch, BranchExpectedRouteDto evaluation) {
        Schedule start = trip.start();
        Schedule end = trip.end();
        Route route = start.getRoute();
        Company company = branch.getCompany();
        CombinedTripDto.CompanyInfo companyInfo = company == null
                ? null
                : new CombinedTripDto.CompanyInfo(company.getId(), company.getName());
        DailyOperationBasicProjection operation = evaluation.getOperation();
        CombinedTripDto.OperationInfo operationInfo = operation == null
                ? null
                : new CombinedTripDto.OperationInfo(
                        operation.getId(),
                        operation.getOperationDate(),
                        operation.getForcedRoute(),
                        operation.getForcedStatus(),
                        operation.getManualMessage());

        CombinedTripDto.Leg leg = new CombinedTripDto.Leg(
                toStop(start),
                toStop(end),
                new CombinedTripDto.RouteInfo(route.getId(), route.getName(), route.getDescription()),
                new CombinedTripDto.BranchInfo(
                        branch.getId(),
                        branch.getName(),
                        branch.getDepartureTime(),
                        branch.getAvailability(),
                        companyInfo),
                evaluation.getStatus(),
                operationInfo);

        return new CombinedTripDto(
                start.getTime(),
                end.getTime(),
                Duration.between(start.getTime(), end.getTime()).toMinutes(),
                0,
                false,
                List.of(leg));
    }

    private CombinedTripDto.Stop toStop(Schedule schedule) {
        Dock dock = schedule.getDock();
        return new CombinedTripDto.Stop(
                schedule.getId(),
                new CombinedTripDto.DockInfo(
                        dock.getId(),
                        dock.getName(),
                        dock.getType(),
                        dock.getLatitude(),
                        dock.getLongitude()),
                schedule.getTime());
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