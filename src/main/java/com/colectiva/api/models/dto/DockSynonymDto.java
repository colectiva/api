package com.colectiva.api.models.dto;

import com.colectiva.api.models.DockSynonym;

public record DockSynonymDto(Long id, String synonym) {
    public static DockSynonymDto from(DockSynonym synonym) {
        return new DockSynonymDto(synonym.getId(), synonym.getSynonym());
    }
}
