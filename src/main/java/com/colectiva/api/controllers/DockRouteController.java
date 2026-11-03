package com.colectiva.api.controllers;

import com.colectiva.api.models.dto.DockRouteRequest;
import com.colectiva.api.models.dto.DockRouteResponse;
import com.colectiva.api.services.DockRouteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/routes")
public class DockRouteController {

    private final DockRouteService dockRouteService;

    public DockRouteController(DockRouteService dockRouteService) {
        this.dockRouteService = dockRouteService;
    }

    @PostMapping("/{routeId}/geometry")
    @PreAuthorize("hasAnyAuthority('Map.Viewer')")
    public ResponseEntity<DockRouteResponse> getRouteGeometry(
            @PathVariable String routeId,
            @RequestBody DockRouteRequest request) {
        return ResponseEntity.ok(dockRouteService.findRoute(
                routeId, request.originDockId(), request.destinationDockId()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<RouteErrorResponse> handleResponseStatusException(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode())
                .body(new RouteErrorResponse(exception.getReason()));
    }

    public record RouteErrorResponse(String reason) {}
}
