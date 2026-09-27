package com.colectiva.api.models.tide.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.List;

public record NetworkSourceDto(
        long id,
        @JsonAlias("nombre") String name
) {}