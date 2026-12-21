package com.colectiva.api.controllers;

import com.colectiva.api.models.dto.DockSynonymDto;
import com.colectiva.api.services.DockSynonymService;
import org.springframework.data.rest.webmvc.RepositoryRestController;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RepositoryRestController
@ResponseBody
public class DockSynonymController {
    private final DockSynonymService synonyms;

    public DockSynonymController(DockSynonymService synonyms) {
        this.synonyms = synonyms;
    }

    @GetMapping("/docks/{dockId}/synonyms")
    public List<DockSynonymDto> list(@PathVariable Long dockId) {
        return synonyms.list(dockId);
    }

    @PostMapping("/docks/{dockId}/synonyms")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('Dock.Manage')")
    public DockSynonymDto add(@PathVariable Long dockId, @RequestBody SynonymRequest request) {
        return synonyms.add(dockId, request.synonym());
    }

    @DeleteMapping("/docks/{dockId}/synonyms/{synonymId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('Dock.Manage')")
    public void delete(@PathVariable Long dockId, @PathVariable Long synonymId) {
        synonyms.delete(dockId, synonymId);
    }

    public record SynonymRequest(String synonym) {}
}
