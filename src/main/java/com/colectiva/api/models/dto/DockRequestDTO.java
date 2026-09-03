package com.colectiva.api.models.dto;
import lombok.Data;

@Data
public class DockRequestDTO {
    private String name;
    private Double latitude;
    private Double longitude;
    private Long viaId;
}