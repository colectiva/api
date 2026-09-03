package com.colectiva.api.controllers;
import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.RouteGenerationRequest;
import com.colectiva.api.repositories.ItineraryRepository;
import com.colectiva.api.services.RouteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/routes/generate")
@RequiredArgsConstructor
public class RouteGenerationController {

    private final RouteService routeService;
    private final ItineraryRepository itineraryRepository;

    @PostMapping
    @PreAuthorize("hasAuthority('Route.Manage')")
    public ResponseEntity<Route> generateRoute(@RequestBody RouteGenerationRequest request) {

        Itinerary itinerary = itineraryRepository.findWithDetailsById(request.getItineraryId())
                .orElseThrow(() -> new IllegalArgumentException("Itinerario no encontrado"));

        Route route = routeService.generateFromItinerary(
                itinerary,
                request.getStartTime(),
                request.getName(),
                request.getDescription(),
                request.getAvailability(),
                request.getCompanyId()
        );

        return ResponseEntity.ok(route);
    }
}

