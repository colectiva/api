package com.colectiva.api.models.tide.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.List;

public record NetworkStationDto(
        @JsonAlias("sitecode") Long siteCode,
        String nombre,
        String distrito,
        String rio,
        Double lat,
        Double lon,
        @JsonAlias("redes_id") Long redesId,
        @JsonAlias("nivel_de_alerta") Double nivelDeAlerta,
        @JsonAlias("nivel_de_evacuacion") Double nivelDeEvacuacion,
        @JsonAlias("nivel_de_aguas_bajas") Double nivelDeAguasBajas
) {
}
