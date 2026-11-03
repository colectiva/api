package com.colectiva.api.controllers.geo.foundations.point;

import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.colectiva.api.models.geo.foundations.nodes.dto.*;
import com.colectiva.api.services.geo.foundations.nodes.PointService;
import com.colectiva.api.services.geo.foundations.nodes.impl.NetworkLoadRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Controller
@RequestMapping("/maps/points")
public class PointsController {

    private final PointService pointService;

    @Autowired
    public PointsController(PointService pointService) {
        this.pointService = pointService;
    }

    @GetMapping("/area")
    @PreAuthorize("hasAnyAuthority('Map.Viewer')")
    public ResponseEntity<List<Point>> getPointsInArea(
            @RequestParam("n") Double n,
            @RequestParam("s") Double s,
            @RequestParam("w") Double w,
            @RequestParam("e") Double e) {

        return ResponseEntity.ok(pointService.findInArea(n, s, w, e));
    }

    @PostMapping("/bulk-load")
    @PreAuthorize("hasAnyAuthority('Map.Consolidate')")
    public ResponseEntity<List<Point>> bulkLoadNodesAndEdges(@RequestBody NetworkLoadRequest request) {

        return ResponseEntity.ok(pointService.bulkLoad(request));
    }

    public URI locate(Point point) {
        return ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/maps/points/i/{id}")
                .buildAndExpand(point.getId())
                .toUri();
    }
/**/
    @PostMapping
    @PreAuthorize("hasAnyAuthority('Map.Editor')")
    public ResponseEntity<Point> create(@RequestBody PointCreationRequest request) {
        var res = pointService.create(request);
        return ResponseEntity.created(locate(res)).body(res);
    } //*/

    @PostMapping("/i/{id}/navigable-routes")
    @PreAuthorize("hasAnyAuthority('Map.Editor')")
    public ResponseEntity<Point> addNavigableRoute(
            @PathVariable Long id,
            @RequestBody NavigableRouteRequest request) {

        Point updatedPoint = pointService.addNavigableRoute(
                id,
                request.targetId(),
                request.distance(),
                request.via(),
                request.depth(),
                request.capacity()
        );

        return ResponseEntity.ok(updatedPoint);
    }

    @PostMapping("/i/{id}/walkable-routes")
    @PreAuthorize("hasAnyAuthority('Map.Editor')")
    public ResponseEntity<Point> addWalkableRoute(
            @PathVariable Long id,
            @RequestBody WalkableRouteRequest request) {

        Point updatedPoint = pointService.addWalkableRoute(
                id,
                request.targetId(),
                request.distance(),
                request.via()
        );

        return ResponseEntity.ok(updatedPoint);
    }

    @PostMapping("/i/{id}/serviceable-routes")
    @PreAuthorize("hasAnyAuthority('Map.Editor')")
    public ResponseEntity<Point> addServiceableRoute(
            @PathVariable Long id,
            @RequestBody ServiceableRouteRequest request) {

        Point updatedPoint = pointService.addServiceableRoute(
                id,
                request.targetId(),
                request.distance(),
                request.via(),
                request.route(),
                request.sequence()
        );

        return ResponseEntity.ok(updatedPoint);
    }

    @PostMapping("/i/{id}/navigable-routes/new-target")
    @PreAuthorize("hasAnyAuthority('Map.Editor')")
    public ResponseEntity<RouteCreationResult> addNavigableRouteWithNewPoint(
            @PathVariable Long id,
            @RequestBody NewPointNavigableRequest request) {

        return ResponseEntity.ok(pointService.addNavigableRouteWithNewPoint(id, request));
    }

    @PostMapping("/i/{id}/walkable-routes/new-target")
    @PreAuthorize("hasAnyAuthority('Map.Editor')")
    public ResponseEntity<RouteCreationResult> addWalkableRouteWithNewPoint(
            @PathVariable Long id,
            @RequestBody NewPointWalkableRequest request) {

        return ResponseEntity.ok(pointService.addWalkableRouteWithNewPoint(id, request));
    }

    @GetMapping("/filter")
    @PreAuthorize("hasAnyAuthority('Map.Viewer')")
    public ResponseEntity<List<Point>> getFilteredPoints(
            @RequestParam(required = false) String via,
            @RequestParam(required = false) Integer capacity) {

        return ResponseEntity.ok(pointService.findFiltered(via, capacity));
    }

    @GetMapping("/routes/{routeId}/serviceable")
    @PreAuthorize("hasAnyAuthority('Map.Viewer')")
    public ResponseEntity<List<Point>> getPointsByRoute(@PathVariable String routeId) {
        return ResponseEntity.ok(pointService.bulkLoadOfRoute(routeId));
    }

    @GetMapping("/all")
    @PreAuthorize("hasAnyAuthority('Map.Viewer')")
    public ResponseEntity<List<Point>> list() {
        return ResponseEntity.ok(pointService.list());
    } /*

    @GetMapping("/search")
    public ResponseEntity<Page<Point>> search(@RequestParam("latitude") String rawLat, @RequestParam("longitude") String rawLon, Pageable pageable) {
        Double latitude = Double.valueOf(rawLat);
        Double longitude = Double.valueOf(rawLon);
        return ResponseEntity.ok(pointService.find(latitude, longitude, pageable));
    }

    @GetMapping("/i/{id}")
    public ResponseEntity<Point> findById(@PathVariable Long id) {
        return ResponseEntity.ok(pointService.getById(id));
    }

    @PutMapping("/i/{id}")
    @PreAuthorize("hasAnyAuthority('Point.edit', 'Map.editor')")
    public ResponseEntity<Point> edit(@PathVariable Long id, @RequestBody PointCreationRequest request) {
        return ResponseEntity.ok(pointService.edit(id, request));
    }

    @DeleteMapping("/i/{id}")
    @PreAuthorize("hasAnyAuthority('Point.delete', 'Map.editor')")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        pointService.permanentlyDelete(id);
        return ResponseEntity.ok().build();
    } //*/

}
