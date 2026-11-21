package com.colectiva.api.services;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.DockSynonym;
import com.colectiva.api.models.dto.DockSynonymDto;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.repositories.DockSynonymRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DockSearchServiceTest {
    private final DockRepository docks = mock(DockRepository.class);
    private final DockSynonymRepository synonyms = mock(DockSynonymRepository.class);
    private final DockSearchService service = new DockSearchService(docks, synonyms);

    @Test
    void attachesSynonymsToEachResultWithoutChangingPageMetadata() {
        Dock first = new Dock();
        first.setId(1L);
        Dock second = new Dock();
        second.setId(2L);
        DockSynonym synonym = new DockSynonym();
        synonym.setDock(first);
        synonym.setId(4L);
        synonym.setSynonym("salita");
        var pageable = PageRequest.of(0, 2);
        when(docks.findNearby("salita", -34.0, -58.0, pageable))
                .thenReturn(new PageImpl<>(List.of(first, second), pageable, 3));
        when(synonyms.findByDockIdInOrderById(List.of(1L, 2L))).thenReturn(List.of(synonym));

        var result = service.findNearby("salita", -34.0, -58.0, pageable);
        assertEquals(3, result.getTotalElements());
        assertEquals(List.of(new DockSynonymDto(4L, "salita")), result.getContent().get(0).synonyms());
        assertEquals(List.of(), result.getContent().get(1).synonyms());
    }

    @Test
    void avoidsSynonymQueryForEmptyPage() {
        var pageable = PageRequest.of(0, 2);
        when(docks.findNearby(null, -34.0, -58.0, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));
        assertTrue(service.findNearby(null, -34.0, -58.0, pageable).isEmpty());
        verifyNoInteractions(synonyms);
    }
}
