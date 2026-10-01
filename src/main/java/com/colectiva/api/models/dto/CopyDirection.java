package com.colectiva.api.models.dto;

public enum CopyDirection {
    FROM, // Copiar los que tienen distance >= referenceDistance
    TO    // Copiar los que tienen distance <= referenceDistance
}
