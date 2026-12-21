package com.colectiva.api.controllers.geo.maps.vias;

import com.colectiva.api.models.geo.maps.Via;
import com.colectiva.api.models.geo.maps.dto.ViaCreationRequest;
import com.colectiva.api.services.geo.maps.ViaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/vias")
public class ViaMainController {

    private final ViaService viaService;

    @Autowired
    public ViaMainController(ViaService viaService) {
        this.viaService = viaService;
    }

    public URI locate(Via via) {
        return ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(via.getId())
                .toUri();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Via> getById(@PathVariable long id) {
        return ResponseEntity.ok(viaService.getById(id));
    }

    @GetMapping
    public ResponseEntity<Page<Via>> search(@RequestParam(defaultValue = "") String q, Pageable pageable) {
        return ResponseEntity.ok(viaService.search(q, pageable));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('Via.create', 'Map.Editor')")
    public ResponseEntity<Via> create(@RequestBody ViaCreationRequest request) {
        var via = viaService.create(request);
        return ResponseEntity
                .created(locate(via))
                .body(via);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('Via.edit', 'Map.Editor')")
    public ResponseEntity<Via> edit(@PathVariable long id, @RequestBody ViaCreationRequest request) {
        return ResponseEntity.ok(viaService.edit(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('Via.remove', 'Map.Editor')")
    public ResponseEntity<?> remove(@PathVariable long id) {
        viaService.remove(id);
        return ResponseEntity.status(200).build();
    }

    @PostMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('Via.restore', 'Map.Editor')")
    public ResponseEntity<Via> restore(@PathVariable long id) {
        return ResponseEntity.ok(viaService.restore(id));
    }

}
