package com.colectiva.api.models.dto;

import java.time.LocalTime;

public record BranchRequestFromDockDto (
        String name,
        String availability,
        Long company,
        Long departureDock,
        LocalTime departureTime,
        Long id
) {}
