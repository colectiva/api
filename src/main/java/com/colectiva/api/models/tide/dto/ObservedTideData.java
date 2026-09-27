package com.colectiva.api.models.tide.dto;

import java.sql.Timestamp;

public record ObservedTideData(
        long obsId,
        Timestamp start
) {
}
