package com.colectiva.api.services;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.DockSynonym;
import com.colectiva.api.models.dto.DockSynonymDto;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.repositories.DockSynonymRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DockSynonymService {
    private final DockRepository docks;
    private final DockSynonymRepository synonyms;

    public DockSynonymService(DockRepository docks, DockSynonymRepository synonyms) {
        this.docks = docks;
        this.synonyms = synonyms;
    }

    @Transactional(readOnly = true)
    public List<DockSynonymDto> list(Long dockId) {
        findDock(dockId);
        return synonyms.findByDockIdOrderById(dockId).stream().map(DockSynonymDto::from).toList();
    }

    @Transactional
    public DockSynonymDto add(Long dockId, String value) {
        String normalized = value == null ? "" : value.strip();
        if (normalized.isEmpty() || normalized.codePointCount(0, normalized.length()) > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El sinónimo debe tener entre 1 y 255 caracteres");
        }
        DockSynonym synonym = new DockSynonym();
        synonym.setDock(findDock(dockId));
        synonym.setSynonym(normalized);
        return DockSynonymDto.from(synonyms.save(synonym));
    }

    @Transactional
    public void delete(Long dockId, Long synonymId) {
        findDock(dockId);
        DockSynonym synonym = synonyms.findByIdAndDockId(synonymId, dockId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sinónimo no encontrado"));
        synonyms.delete(synonym);
    }

    private Dock findDock(Long dockId) {
        return docks.findById(dockId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Muelle no encontrado"));
    }
}
