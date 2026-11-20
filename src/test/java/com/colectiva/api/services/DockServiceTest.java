package com.colectiva.api.services;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.DockType;
import com.colectiva.api.models.dto.DockRequestDTO;
import com.colectiva.api.models.geo.maps.Via;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.repositories.geo.maps.ViaRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DockServiceTest {
    private final DockRepository docks = mock(DockRepository.class);
    private final ViaRepository vias = mock(ViaRepository.class);
    private final DockService service = new DockService(docks, vias);

    @Test
    void updatesExistingDockAndItsVia() {
        Dock dock = new Dock();
        dock.setId(1L);
        Via via = new Via();
        when(docks.findById(1L)).thenReturn(Optional.of(dock));
        when(vias.findById(2L)).thenReturn(Optional.of(via));
        when(docks.save(dock)).thenReturn(dock);
        DockRequestDTO request = new DockRequestDTO();
        request.setViaId(2L);
        request.setName("Dock");
        request.setLatitude(-34.0);
        request.setLongitude(-58.0);
        request.setType(DockType.PUBLIC);

        assertSame(dock, service.updateDock(1L, request));
        assertEquals("Dock", dock.getName());
        assertEquals(-34.0, dock.getLatitude());
        assertEquals(-58.0, dock.getLongitude());
        assertEquals(DockType.PUBLIC, dock.getType());
        assertSame(via, dock.getVia());
    }

    @Test
    void missingDockOrViaDoesNotSave() {
        DockRequestDTO request = new DockRequestDTO();
        request.setViaId(2L);
        assertThrows(EntityNotFoundException.class, () -> service.updateDock(1L, request));
        verifyNoInteractions(vias);
        when(docks.findById(1L)).thenReturn(Optional.of(new Dock()));
        assertThrows(EntityNotFoundException.class, () -> service.updateDock(1L, request));
        verify(docks, never()).save(any());
    }
}
