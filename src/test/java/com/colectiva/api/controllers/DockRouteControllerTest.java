package com.colectiva.api.controllers;

import com.colectiva.api.services.DockRouteService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class DockRouteControllerTest {

    @Test
    void responseStatusExceptionIncludesReasonInResponseBody() {
        DockRouteController controller = new DockRouteController(mock(DockRouteService.class));

        ResponseEntity<DockRouteController.RouteErrorResponse> response =
                controller.handleResponseStatusException(
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Origin dock not found"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Origin dock not found", response.getBody().reason());
    }
}
