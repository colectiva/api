package com.colectiva.api.models;

import lombok.Data;

import java.time.LocalTime;

// Datos para generar o editar un recorrido.
@Data
public class RouteGenerationRequest {
    private Long id;
    private Long itineraryId;
    private LocalTime startTime; // Spring formatea "HH:mm:ss" a LocalTime automáticamente
    private String name;
    private String description;
    private Long branchId;
    private boolean original;
}
