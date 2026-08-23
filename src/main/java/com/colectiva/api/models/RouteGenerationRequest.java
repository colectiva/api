package com.colectiva.api.models;

import lombok.Data;

import java.time.LocalTime;

// DTO para recibir el JSON del POST
@Data
public class RouteGenerationRequest {
    private Long itineraryId;
    private LocalTime startTime; // Spring formatea "HH:mm:ss" a LocalTime automáticamente
    private String name;
    private String description;
    private String availability;
    private Long companyId;
}
