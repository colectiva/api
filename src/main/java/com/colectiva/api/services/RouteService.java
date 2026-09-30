package com.colectiva.api.services;

import com.colectiva.api.models.*;
import com.colectiva.api.repositories.BranchRepository;
import com.colectiva.api.repositories.CompanyRepository;
import com.colectiva.api.repositories.RouteRepository;
import com.colectiva.api.repositories.ScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalTime;

@Service
@RequiredArgsConstructor
public class RouteService {

    private final RouteRepository routeRepository;
    private final ScheduleRepository scheduleRepository;
    private final CompanyRepository companyRepository;
    private final BranchRepository branchRepository;

    @Transactional
    public Route generateFromItinerary(Itinerary itinerary, LocalTime startTime, String name, String description, Long branchId, boolean original) {

        // Crear ruta
        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() -> new IllegalArgumentException("Ramal no encontrado"));

        Route route = new Route();
        route.setName(name);
        route.setDescription(description);
        route.setBranch(branch);
        route.setItinerary(itinerary);
        route.setOriginal(original);
        route = routeRepository.save(route);

        // Horario 00:00 muelle de inicio
        Schedule startSchedule = new Schedule();
        startSchedule.setRoute(route);
        startSchedule.setDock(itinerary.getDock());
        startSchedule.setTime(startTime);
        scheduleRepository.save(startSchedule);

        LocalTime currentTime = startTime;

        // Crear resto de horarios
        for (Stopover stopover : itinerary.getStopovers()) {
            LocalTime stopTime = startTime.plusSeconds(stopover.getDistance());

            Schedule stopSchedule = new Schedule();
            stopSchedule.setRoute(route);
            stopSchedule.setDock(stopover.getDock());
            stopSchedule.setTime(stopTime);
            scheduleRepository.save(stopSchedule);
        }

        return route;
    }
}