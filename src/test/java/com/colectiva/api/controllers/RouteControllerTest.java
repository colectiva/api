package com.colectiva.api.controllers;

import com.colectiva.api.models.dto.CreateRouteWithoutItineraryRequest;
import com.colectiva.api.models.dto.CreatedItineraryDto;
import com.colectiva.api.models.dto.CreatedRouteDto;
import com.colectiva.api.services.ItineraryFromRouteService;
import com.colectiva.api.services.RouteService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RouteControllerTest {
    private final RouteService routes = mock(RouteService.class);
    private final ItineraryFromRouteService itineraries = mock(ItineraryFromRouteService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new RouteController(routes, itineraries)).build();

    @Test
    void createsRouteWithoutItinerary() throws Exception {
        var request = new CreateRouteWithoutItineraryRequest("Ruta", "Descripción", 2L, null);
        when(routes.createWithoutItinerary(request))
                .thenReturn(new CreatedRouteDto(5L, "Ruta", "Descripción", 2L, false));

        mvc.perform(post("/api/routes/without-itinerary").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ruta\",\"description\":\"Descripción\",\"branchId\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.branchId").value(2));
        verify(routes).createWithoutItinerary(request);
    }

    @Test
    void itineraryUsesBranchStartByDefaultAndAcceptsFalse() throws Exception {
        var response = new CreatedItineraryDto(9L, "Ruta", "Descripción", 10L, List.of());
        when(itineraries.create(5L, true)).thenReturn(response);
        when(itineraries.create(5L, false)).thenReturn(response);

        mvc.perform(post("/api/routes/5/itineraries"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dockId").value(10));
        mvc.perform(post("/api/routes/5/itineraries").param("useBranchStartTime", "false"))
                .andExpect(status().isCreated());

        verify(itineraries).create(5L, true);
        verify(itineraries).create(5L, false);
    }
}
