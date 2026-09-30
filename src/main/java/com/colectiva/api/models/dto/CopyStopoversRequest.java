package com.colectiva.api.models.dto;

import lombok.Data;

@Data
public class CopyStopoversRequest {
    private Long sourceItineraryId;
    private Long targetItineraryId;
    private Integer referenceDistance;
    private CopyDirection direction;
    private Integer distanceOffset;
}
