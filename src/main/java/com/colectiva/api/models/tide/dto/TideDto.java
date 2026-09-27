package com.colectiva.api.models.tide.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.List;

public record TideDto(
        @JsonAlias({"prono_id", "obs_id"}) Long id,
        String timestart,
        String timeend,
        Double valor
) {}