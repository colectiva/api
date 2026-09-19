package com.colectiva.api.controllers.geo.foundations.edges;

import com.colectiva.api.repositories.geo.foundations.nodes.PointRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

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

        Double newDistance = (Double) updates.get("distance");

        pointRepository.updateNavigableDistance(id, newDistance);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/w/{id}")
    @PreAuthorize("hasAnyAuthority('Map.Editor')")
    public ResponseEntity<Void> updateWalkable(@PathVariable Long id, @RequestBody Map<String, Object> updates) {

        Double newDistance = (Double) updates.get("distance");

        pointRepository.updateWalkableDistance(id, newDistance);
        return ResponseEntity.noContent().build();
    }

}
