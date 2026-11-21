package com.colectiva.api.services;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.dto.DockSearchDto;
import com.colectiva.api.models.dto.DockSynonymDto;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.repositories.DockSynonymRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DockSearchService {
    private final DockRepository docks;
    private final DockSynonymRepository synonyms;

    public DockSearchService(DockRepository docks, DockSynonymRepository synonyms) {
        this.docks = docks;
        this.synonyms = synonyms;
    }

    @Transactional(readOnly = true)
    public Page<DockSearchDto> findNearby(String q, Double lat, Double lng, Pageable pageable) {
        Page<Dock> page = docks.findNearby(q, lat, lng, pageable);
        if (page.isEmpty()) {
            return page.map(dock -> DockSearchDto.from(dock, List.of()));
        }
        Map<Long, List<DockSynonymDto>> byDock = synonyms.findByDockIdInOrderById(
                page.getContent().stream().map(Dock::getId).toList()).stream()
                .collect(Collectors.groupingBy(s -> s.getDock().getId(),
                        Collectors.mapping(DockSynonymDto::from, Collectors.toList())));
        return page.map(dock -> DockSearchDto.from(dock, byDock.getOrDefault(dock.getId(), List.of())));
    }
}
