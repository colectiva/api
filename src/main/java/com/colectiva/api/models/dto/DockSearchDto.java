package com.colectiva.api.models.dto;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.DockType;
import com.colectiva.api.models.geo.maps.Via;
import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;
import java.util.List;

@Relation(collectionRelation = "docks")
public record DockSearchDto(Long id, String name, Double latitude, Double longitude, Via via,
                            LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime deletedAt,
                            DockType type, List<DockSynonymDto> synonyms) {
    public static DockSearchDto from(Dock dock, List<DockSynonymDto> synonyms) {
        return new DockSearchDto(dock.getId(), dock.getName(), dock.getLatitude(), dock.getLongitude(),
                dock.getVia(), dock.getCreatedAt(), dock.getUpdatedAt(), dock.getDeletedAt(), dock.getType(), synonyms);
    }
}
