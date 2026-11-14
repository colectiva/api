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

        Route route;
        if (request.getId() == null) {
            route = routeService.generateFromItinerary(
                    itinerary,
                    request.getStartTime(),
                    request.getName(),
                    request.getDescription(),
                    request.getBranchId(),
                    request.isOriginal()
            );
        } else {
            route = routeService.updateFromItinerary(
                    request.getId(),
                    itinerary,
                    request.getStartTime(),
                    request.getName(),
                    request.getDescription(),
                    request.getBranchId(),
                    request.isOriginal()
            );
        }

        return ResponseEntity.ok(route);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('Route.Manage')")
    public ResponseEntity<Route> updateRoute(@PathVariable Long id, @RequestBody RouteGenerationRequest request) {
        Itinerary itinerary = itineraryRepository.findWithDetailsById(request.getItineraryId())
                .orElseThrow(() -> new IllegalArgumentException("Itinerario no encontrado"));

        return ResponseEntity.ok(routeService.updateFromItinerary(
                id,
                itinerary,
                request.getStartTime(),
                request.getName(),
                request.getDescription(),
                request.getBranchId(),
                request.isOriginal()
        ));
    }
}
