package com.colectiva.api.controllers.geo.foundations.point;

import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.colectiva.api.models.geo.foundations.nodes.dto.PointCreationRequest;
import com.colectiva.api.services.geo.foundations.nodes.PointService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/maps/points")
public class PointsController {

    private final PointService pointService;

    @Autowired
    public PointsController(PointService pointService) {
        this.pointService = pointService;
    }

    public URI locate(Point point) {
        return ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/maps/points/i/{id}")
                .buildAndExpand(point.getId())
                .toUri();
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('Point.create', 'Map.editor')")
    public ResponseEntity<Point> create(@RequestBody PointCreationRequest request) {
        var res = pointService.create(request);
        return ResponseEntity.created(locate(res)).body(res);
    }

    @GetMapping("/all")
    public ResponseEntity<List<Point>> list() {
        return ResponseEntity.ok(pointService.list());
    }

    @GetMapping("/search")
    public ResponseEntity<Page<Point>> search(@RequestParam("latitude") String rawLat, @RequestParam("longitude") String rawLon, Pageable pageable) {
        long latitude = Long.valueOf(rawLat);
        long longitude = Long.valueOf(rawLon);
        return ResponseEntity.ok(pointService.find(latitude, longitude, pageable));
    }

    @GetMapping("/i/{id}")
    public ResponseEntity<Point> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(pointService.getById(id));
    }

    @PutMapping("/i/{id}")
    @PreAuthorize("hasAnyAuthority('Point.edit', 'Map.editor')")
    public ResponseEntity<Point> edit(@PathVariable UUID id, @RequestBody PointCreationRequest request) {
        return ResponseEntity.ok(pointService.edit(id, request));
    }

    @DeleteMapping("/i/{id}")
    @PreAuthorize("hasAnyAuthority('Point.delete', 'Map.editor')")
    public ResponseEntity<?> delete(@PathVariable UUID id) {
        pointService.permanentlyDelete(id);
        return ResponseEntity.ok().build();
    }

}
