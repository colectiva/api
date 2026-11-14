package com.colectiva.api.controllers;

import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.RouteGenerationRequest;
import com.colectiva.api.repositories.ItineraryRepository;
import com.colectiva.api.services.RouteService;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

class RouteGenerationControllerTest {
    private final RouteService routes = mock(RouteService.class);
    private final ItineraryRepository itineraries = mock(ItineraryRepository.class);
    private final RouteGenerationController controller = new RouteGenerationController(routes, itineraries);

    @Test
    void postWithExistingIdUpdatesTheRouteInsteadOfGeneratingAnother() {
        Itinerary itinerary = new Itinerary();
        Route route = new Route();
        route.setId(7L);
        RouteGenerationRequest request = new RouteGenerationRequest();
        request.setId(7L);
        request.setItineraryId(3L);
        request.setStartTime(LocalTime.of(9, 0));
        request.setName("Updated route");
        request.setDescription("Updated description");
        request.setBranchId(2L);
        request.setOriginal(true);
        when(itineraries.findWithDetailsById(3L)).thenReturn(Optional.of(itinerary));
        when(routes.updateFromItinerary(7L, itinerary, LocalTime.of(9, 0),
                "Updated route", "Updated description", 2L, true)).thenReturn(route);

        var response = controller.generateRoute(request);

        assertSame(route, response.getBody());
        verify(routes).updateFromItinerary(7L, itinerary, LocalTime.of(9, 0),
                "Updated route", "Updated description", 2L, true);
        verify(routes, never()).generateFromItinerary(
                any(), any(), any(), any(), any(), anyBoolean());
    }
}
