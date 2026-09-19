package com.colectiva.api.models.dto;
import com.colectiva.api.models.DockType;
import lombok.Data;

@Data
public class DockRequestDTO {
    private String name;
    private Double latitude;
    private Double longitude;
    private Long viaId;
    private DockType type; 
}