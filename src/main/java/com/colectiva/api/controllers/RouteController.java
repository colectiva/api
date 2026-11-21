package com.colectiva.api.controllers;

import com.colectiva.api.models.dto.CreateRouteWithoutItineraryRequest;
import com.colectiva.api.models.dto.CreatedItineraryDto;
import com.colectiva.api.models.dto.CreatedRouteDto;
import com.colectiva.api.services.ItineraryFromRouteService;
import com.colectiva.api.services.RouteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/routes")
@RequiredArgsConstructor
public class RouteController {
    private final RouteService routes;
    private final ItineraryFromRouteService itineraries;

    @PostMapping("/without-itinerary")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('Route.Manage')")
    public CreatedRouteDto createWithoutItinerary(@RequestBody CreateRouteWithoutItineraryRequest request) {
        return routes.createWithoutItinerary(request);
    }

    @PostMapping("/{routeId}/itineraries")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('Itinerary.Manage') and hasAuthority('Stopover.Manage')")
    public CreatedItineraryDto createItinerary(
            @PathVariable Long routeId,
            @RequestParam(defaultValue = "true") boolean useBranchStartTime) {
        return itineraries.create(routeId, useBranchStartTime);
    }
}
