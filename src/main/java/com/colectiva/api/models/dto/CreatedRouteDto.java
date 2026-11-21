package com.colectiva.api.models.dto;

public record CreatedRouteDto(Long id, String name, String description, Long branchId, boolean original) {}
