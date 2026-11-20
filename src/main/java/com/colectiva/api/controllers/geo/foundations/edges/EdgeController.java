package com.colectiva.api.controllers.geo.foundations.edges;

import com.colectiva.api.repositories.geo.foundations.nodes.PointRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/maps/edges")
public class EdgeController {


    private final PointRepository pointRepository;

    public EdgeController(PointRepository pointRepository) {
        this.pointRepository = pointRepository;
    }

    @PatchMapping("/n/{id}")
    @PreAuthorize("hasAnyAuthority('Map.Editor')")
    public ResponseEntity<Void> updateNavigable(@PathVariable Long id, @RequestBody Map<String, Object> updates) {

        Double newDistance = distance(updates);

        pointRepository.updateNavigableDistance(id, newDistance);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/w/{id}")
    @PreAuthorize("hasAnyAuthority('Map.Editor')")
    public ResponseEntity<Void> updateWalkable(@PathVariable Long id, @RequestBody Map<String, Object> updates) {

        Double newDistance = distance(updates);

        pointRepository.updateWalkableDistance(id, newDistance);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/n/{id}")
    @PreAuthorize("hasAnyAuthority('Map.Editor')")
    public ResponseEntity<Void> deleteNavigable(@PathVariable Long id) {
        pointRepository.deleteNavigable(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/w/{id}")
    @PreAuthorize("hasAnyAuthority('Map.Editor')")
    public ResponseEntity<Void> deleteWalkable(@PathVariable Long id) {
        pointRepository.deleteWalkable(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/s/{id}")
    @PreAuthorize("hasAnyAuthority('Map.Editor')")
    public ResponseEntity<Void> deleteServiceable(@PathVariable Long id) {
        pointRepository.deleteServiceable(id);
        return ResponseEntity.noContent().build();
    }

    private Double distance(Map<String, Object> updates) {
        if (!(updates.get("distance") instanceof Number number)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A numeric distance is required");
        }
        return number.doubleValue();
    }
}
