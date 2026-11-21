package com.colectiva.api.services;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.DockSynonym;
import com.colectiva.api.models.dto.DockSynonymDto;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.repositories.DockSynonymRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DockSynonymServiceTest {
    private final DockRepository docks = mock(DockRepository.class);
    private final DockSynonymRepository synonyms = mock(DockSynonymRepository.class);
    private final DockSynonymService service = new DockSynonymService(docks, synonyms);

    @Test
    void listsAndAddsSynonymsForAnExistingDock() {
        Dock dock = new Dock();
        when(docks.findById(1L)).thenReturn(Optional.of(dock));
        DockSynonym existing = new DockSynonym();
        existing.setId(7L);
        existing.setSynonym("salita");
        when(synonyms.findByDockIdOrderById(1L)).thenReturn(List.of(existing));
        assertEquals(List.of(new DockSynonymDto(7L, "salita")), service.list(1L));

        when(synonyms.save(any())).thenAnswer(invocation -> {
            DockSynonym saved = invocation.getArgument(0);
            assertSame(dock, saved.getDock());
            saved.setId(8L);
            return saved;
        });
        assertEquals(new DockSynonymDto(8L, "hospital capitán"), service.add(1L, "  hospital capitán  "));
    }

    @Test
    void rejectsBlankAndMissingDockOrSynonym() {
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.add(1L, "  ")).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.add(1L, "x".repeat(256))).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class, () -> service.list(1L)).getStatusCode());
        when(docks.findById(1L)).thenReturn(Optional.of(new Dock()));
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class, () -> service.delete(1L, 7L)).getStatusCode());
        verify(synonyms, never()).delete(any());
    }

    @Test
    void deletesOnlySynonymBelongingToDock() {
        when(docks.findById(1L)).thenReturn(Optional.of(new Dock()));
        DockSynonym synonym = new DockSynonym();
        when(synonyms.findByIdAndDockId(7L, 1L)).thenReturn(Optional.of(synonym));
        service.delete(1L, 7L);
        verify(synonyms).delete(synonym);
    }
}
