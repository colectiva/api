package com.colectiva.api.services;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Company;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.DockType;
import com.colectiva.api.models.OperationStatus;
import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.dto.BranchExpectedRouteDto;
import com.colectiva.api.models.dto.CombinedTripDto;
import com.colectiva.api.models.dto.RouteStatus;
import com.colectiva.api.models.projections.DailyOperationBasicProjection;
import com.colectiva.api.models.projections.RouteNoBranchProjection;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.repositories.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CombinedTripService {

    private final ScheduleRepository scheduleRepository;
    private final DockRepository dockRepository;
    private final BranchService branchService;

    @Transactional(readOnly = true)
    public List<CombinedTripDto> findTrips(
            Long origin, Long destination, LocalTime time, LocalDate date,
            int minTransferMinutes, int maxTransfers, int limit) {
        if (origin == null || destination == null || origin.equals(destination) || time == null || date == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Two different docks, a date and a time are required");
        }
        if (minTransferMinutes < 0 || minTransferMinutes > 180 || maxTransfers < 0 || maxTransfers > 3
                || limit < 1 || limit > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid trip search limits");
        }
        if (!dockRepository.existsById(origin) || !dockRepository.existsById(destination)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Origin or destination dock not found");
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
        List<Schedule> schedules = scheduleRepository.findForTripPlanning(time, weekday);
        Map<Long, BranchExpectedRouteDto> evaluations = new HashMap<>();
        Map<Long, List<Schedule>> byRoute = new HashMap<>();
        Map<Long, List<Schedule>> departures = new HashMap<>();

        for (Schedule schedule : schedules) {
            byRoute.computeIfAbsent(schedule.getRoute().getId(), ignored -> new ArrayList<>()).add(schedule);
            departures.computeIfAbsent(schedule.getDock().getId(), ignored -> new ArrayList<>()).add(schedule);
        }
        Comparator<Schedule> scheduleOrder = Comparator.comparing(Schedule::getTime).thenComparing(Schedule::getId);
        byRoute.values().forEach(list -> list.sort(scheduleOrder));
        departures.values().forEach(list -> list.sort(scheduleOrder));

        Comparator<Path> pathOrder = Comparator.comparing(Path::arrival)
                .thenComparingInt(path -> path.legs().size())
                .thenComparing(Path::departure)
                .thenComparing(CombinedTripService::compareTransferTimes)
                .thenComparing(Path::key);
        PriorityQueue<Path> queue = new PriorityQueue<>(pathOrder);
        queue.add(new Path(origin, time, time, List.of(), Set.of(origin), Set.of(), ""));
        List<CombinedTripDto> results = new ArrayList<>();
        Set<TripKey> seenTrips = new HashSet<>();

        while (!queue.isEmpty() && results.size() < limit) {
            Path path = queue.remove();
            if (path.dockId().equals(destination)) {
                TripKey tripKey = new TripKey(
                        path.legs().stream().map(leg -> leg.start().getRoute().getId()).toList(),
                        path.legs().getFirst().start().getId(),
                        path.legs().getLast().end().getId());
                if (seenTrips.add(tripKey)) {
                    results.add(toDto(path, evaluations));
                }
                continue;
            }
            if (path.legs().size() >= maxTransfers + 1) {
                continue;
            }

            long earliestSecond = path.arrival().toSecondOfDay()
                    + (path.legs().isEmpty() ? 0L : minTransferMinutes * 60L);
            if (earliestSecond >= 24 * 60 * 60) {
                continue;
            }
            for (Schedule start : departures.getOrDefault(path.dockId(), List.of())) {
                if (start.getTime().toSecondOfDay() < earliestSecond) {
                    continue;
                }
                Branch branch = start.getRoute().getBranch();
                Long branchId = branch.getId();
                if (path.branches().contains(branchId)) {
                    continue;
                }
                BranchExpectedRouteDto evaluation = evaluations.computeIfAbsent(
                        branchId, ignored -> branchService.evaluateExpectedRoute(branch, date));
                if (!isSelectedRoute(start, evaluation)) {
                    continue;
                }
                for (Schedule end : byRoute.get(start.getRoute().getId())) {

                    if (!end.getTime().isAfter(start.getTime())
                            || path.docks().contains(end.getDock().getId())) {
                        continue;
                    }
                    boolean isDestination = end.getDock().getId().equals(destination);
                    if (!isDestination && (path.legs().size() >= maxTransfers
                            || !isTransferDock(end.getDock().getType()))) {
                        continue;
                    }
                    boolean routeReachesDestination = byRoute.get(start.getRoute().getId()).stream()
                            .anyMatch(s -> s.getDock().getId().equals(destination) && s.getTime().isAfter(start.getTime()));

                    if (!isDestination && routeReachesDestination) {
                        continue;
                    }
                    List<Leg> legs = new ArrayList<>(path.legs());
                    legs.add(new Leg(start, end));
                    Set<Long> docks = new HashSet<>(path.docks());
                    docks.add(end.getDock().getId());
                    Set<Long> branches = new HashSet<>(path.branches());
                    branches.add(branchId);
                    queue.add(new Path(end.getDock().getId(), end.getTime(),
                            path.legs().isEmpty() ? start.getTime() : path.departure(),
                            legs, docks, branches, path.key() + ":" + start.getId() + ":" + end.getId()));
                }
            }
        }
        return results;
    }

    private static int compareTransferTimes(Path first, Path second) {
        int transferCount = Math.min(first.legs().size(), second.legs().size()) - 1;
        for (int i = 0; i < transferCount; i++) {
            int comparison = first.legs().get(i).end().getTime()
                    .compareTo(second.legs().get(i).end().getTime());
            if (comparison != 0) {
                return comparison;
            }
        }
        return 0;
    }

    public List<CombinedTripDto> filterRedundantTrips(List<CombinedTripDto> trips) {
        List<CombinedTripDto> filtered = new ArrayList<>();

        for (CombinedTripDto trip : trips) {
            boolean isRedundant = false;

            for (CombinedTripDto other : trips) {
                if (trip.equals(other)) continue;

                if (hasSameRoutes(trip, other)) {
                    if (!other.departureTime().isBefore(trip.departureTime())
                            && !other.arrivalTime().isAfter(trip.arrivalTime())
                            && other.durationMinutes() < trip.durationMinutes()) {
                        isRedundant = true;
                        break;
                    }
                }
            }

            if (!isRedundant) {
                filtered.add(trip);
            }
        }
        return filtered;
    }

    private boolean hasSameRoutes(CombinedTripDto t1, CombinedTripDto t2) {
        if (t1.legs().size() != t2.legs().size()) return false;
        for (int i = 0; i < t1.legs().size(); i++) {
            if (!t1.legs().get(i).route().id().equals(t2.legs().get(i).route().id())) {
                return false;
            }
        }
        return true;
    }

    private boolean isSelectedRoute(Schedule schedule, BranchExpectedRouteDto evaluation) {
        if (evaluation.getOperation() != null
                && evaluation.getOperation().getForcedStatus() == OperationStatus.CANCELLED) {
            return false;
        }
        RouteNoBranchProjection selected = evaluation.getOperation() != null
                && evaluation.getOperation().getForcedRoute() != null
                ? evaluation.getOperation().getForcedRoute() : evaluation.getExpectedRoute();
        return selected != null && selected.getId().equals(schedule.getRoute().getId());
    }

    private boolean isTransferDock(DockType type) {
        return type == DockType.PUBLIC || type == DockType.COMMUNITY;
    }

    private CombinedTripDto toDto(Path path, Map<Long, BranchExpectedRouteDto> evaluations) {
        List<CombinedTripDto.Leg> legs = new ArrayList<>();
        boolean uncertain = false;
        for (int i = 0; i < path.legs().size(); i++) {
            Leg leg = path.legs().get(i);
            Branch branch = leg.start().getRoute().getBranch();
            BranchExpectedRouteDto evaluation = evaluations.get(branch.getId());
            RouteStatus status = evaluation.getExpectedRoute() != null
                    && evaluation.getExpectedRoute().getId().equals(leg.start().getRoute().getId())
                    ? evaluation.getStatus() : RouteStatus.UNKNOWN;
            if (i < path.legs().size() - 1 && evaluation.getOperation() != null
                    && evaluation.getOperation().getForcedStatus() == OperationStatus.DELAYED) {
                uncertain = true;
            }
            Company company = branch.getCompany();
            CombinedTripDto.CompanyInfo companyInfo = company == null ? null
                    : new CombinedTripDto.CompanyInfo(company.getId(), company.getName());
            DailyOperationBasicProjection operation = evaluation.getOperation();
            CombinedTripDto.OperationInfo operationInfo = operation == null ? null
                    : new CombinedTripDto.OperationInfo(operation.getId(), operation.getOperationDate(),
                    operation.getForcedRoute() == null ? null : operation.getForcedRoute(),
                    operation.getForcedStatus(), operation.getManualMessage());
            legs.add(new CombinedTripDto.Leg(stop(leg.start()), stop(leg.end()),
                    new CombinedTripDto.RouteInfo(leg.start().getRoute().getId(),
                            leg.start().getRoute().getName(), leg.start().getRoute().getDescription()),
                    new CombinedTripDto.BranchInfo(branch.getId(), branch.getName(),
                            branch.getDepartureTime(), branch.getAvailability(), companyInfo),
                    status, operationInfo));
        }
        return new CombinedTripDto(path.departure(), path.arrival(),
                Duration.between(path.departure(), path.arrival()).toMinutes(),
                legs.size() - 1, uncertain, List.copyOf(legs));
    }

    private CombinedTripDto.Stop stop(Schedule schedule) {
        Dock dock = schedule.getDock();
        return new CombinedTripDto.Stop(schedule.getId(),
                new CombinedTripDto.DockInfo(dock.getId(), dock.getName(), dock.getType(),
                        dock.getLatitude(), dock.getLongitude()), schedule.getTime());
    }

    private record Leg(Schedule start, Schedule end) {}

    private record TripKey(List<Long> routeIds, Long originScheduleId, Long destinationScheduleId) {}

    private record Path(Long dockId, LocalTime arrival, LocalTime departure, List<Leg> legs,
                        Set<Long> docks, Set<Long> branches, String key) {}
}
