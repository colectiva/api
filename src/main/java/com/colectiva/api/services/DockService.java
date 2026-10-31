package com.colectiva.api.services;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.dto.DockRequestDTO;
import com.colectiva.api.models.geo.maps.Via;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.repositories.geo.maps.ViaRepository; // Asegúrate de tener este repositorio
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DockService {

    private final DockRepository dockRepository;
    private final ViaRepository viaRepository;

    public DockService(DockRepository dockRepository, ViaRepository viaRepository) {
        this.dockRepository = dockRepository;
        this.viaRepository = viaRepository;
    }

    @Transactional
    public Dock updateDock(Long id, DockRequestDTO dto) {
        Dock dock = dockRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Dock no encontrado con ID: " + id));

        Via via = viaRepository.findById(dto.getViaId())
                .orElseThrow(() -> new EntityNotFoundException("Via no encontrada con ID: " + dto.getViaId()));

        dock.setName(dto.getName());
        dock.setLatitude(dto.getLatitude());
        dock.setLongitude(dto.getLongitude());
        dock.setVia(via);
        dock.setType(dto.getType());
        return dockRepository.save(dock);
    }
}