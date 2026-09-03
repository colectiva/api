package com.colectiva.api.controllers;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.dto.DockRequestDTO;
import com.colectiva.api.services.DockService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/docks")
public class DockController {

    private final DockService dockService;

    public DockController(DockService dockService) {
        this.dockService = dockService;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('Dock.Manage')")
    public ResponseEntity<Dock> updateDock(@PathVariable Long id, @RequestBody DockRequestDTO dto) {
        Dock updatedDock = dockService.updateDock(id, dto);
        return ResponseEntity.ok(updatedDock);
    }
}