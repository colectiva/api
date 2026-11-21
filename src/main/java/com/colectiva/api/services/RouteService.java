package com.colectiva.api.services;

import com.colectiva.api.models.*;
import com.colectiva.api.models.dto.CreateRouteWithoutItineraryRequest;
import com.colectiva.api.models.dto.CreatedRouteDto;
import com.colectiva.api.repositories.BranchRepository;
import com.colectiva.api.repositories.CompanyRepository;
import com.colectiva.api.repositories.RouteRepository;
import com.colectiva.api.repositories.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RouteService {

    private final RouteRepository routeRepository;
    private final ScheduleRepository scheduleRepository;
    private final CompanyRepository companyRepository;
    private final BranchRepository branchRepository;

    @Transactional
    public CreatedRouteDto createWithoutItinerary(CreateRouteWithoutItineraryRequest request) {
        if (request.name() == null || request.name().isBlank()
                || request.description() == null || request.branchId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre, descripción y ramal son obligatorios");
        }
        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ramal no encontrado"));
        Route route = new Route();
        updateRouteFields(route, null, request.name(), request.description(), branch, Boolean.TRUE.equals(request.original()));
        route = routeRepository.save(route);
        return new CreatedRouteDto(route.getId(), route.getName(), route.getDescription(),
                branch.getId(), route.getOriginal());
    }

    @Transactional
    public Route generateFromItinerary(Itinerary itinerary, LocalTime startTime, String name, String description, Long branchId, boolean original) {
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new IllegalArgumentException("Ramal no encontrado"));

        Route route = new Route();
        updateRouteFields(route, itinerary, name, description, branch, original);
        route = routeRepository.save(route);

        synchronizeSchedules(route, itinerary, startTime);
        return route;
    }

    @Transactional
    public Route updateFromItinerary(Long routeId, Itinerary itinerary, LocalTime startTime, String name, String description, Long branchId, boolean original) {
        Route route = routeRepository.findById(routeId)
                .orElseThrow(() -> new IllegalArgumentException("Recorrido no encontrado"));
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new IllegalArgumentException("Ramal no encontrado"));

        updateRouteFields(route, itinerary, name, description, branch, original);
        route = routeRepository.save(route);
        synchronizeSchedules(route, itinerary, startTime);
        return route;
    }

    private void updateRouteFields(Route route, Itinerary itinerary, String name, String description, Branch branch, boolean original) {
        route.setName(name);
        route.setDescription(description);
        route.setBranch(branch);
        route.setItinerary(itinerary);
        route.setOriginal(original);
    }

    private void synchronizeSchedules(Route route, Itinerary itinerary, LocalTime startTime) {
        List<GeneratedSchedule> generatedSchedules = new ArrayList<>();
        generatedSchedules.add(new GeneratedSchedule(itinerary.getDock(), startTime));
        for (Stopover stopover : itinerary.getStopovers()) {
            LocalTime stopTime = startTime.plusSeconds(stopover.getDistance());
            generatedSchedules.add(new GeneratedSchedule(stopover.getDock(), stopTime));
        }

        List<Schedule> existingSchedules = scheduleRepository.findByRouteIdOrderByIdAsc(route.getId());
        for (int i = 0; i < generatedSchedules.size(); i++) {
            GeneratedSchedule generated = generatedSchedules.get(i);
            Schedule schedule = i < existingSchedules.size()
                    ? existingSchedules.get(i)
                    : new Schedule();
            schedule.setRoute(route);
            schedule.setDock(generated.dock());
            schedule.setTime(generated.time());
            if (i >= existingSchedules.size()) {
                scheduleRepository.save(schedule);
            }
        }

        if (existingSchedules.size() > generatedSchedules.size()) {
            scheduleRepository.deleteAll(existingSchedules.subList(generatedSchedules.size(), existingSchedules.size()));
        }
    }

    private record GeneratedSchedule(Dock dock, LocalTime time) {}
}