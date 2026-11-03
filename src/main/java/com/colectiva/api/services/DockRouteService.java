package com.colectiva.api.services;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.dto.DockRouteResponse;
import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.repositories.geo.foundations.nodes.PointRepository;
import com.colectiva.api.repositories.geo.foundations.nodes.ServiceableSegmentProjection;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DockRouteService {

    private final DockRepository dockRepository;
    private final PointRepository pointRepository;

    public DockRouteService(DockRepository dockRepository, PointRepository pointRepository) {
        this.dockRepository = dockRepository;
        this.pointRepository = pointRepository;
    }

    public DockRouteResponse findRoute(String routeId, Long originDockId, Long destinationDockId) {
        if (routeId == null || routeId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "routeId is required");
        }
        if (originDockId == null || destinationDockId == null || originDockId.equals(destinationDockId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Two different dock IDs are required");
        }

        Dock originDock = dockRepository.findById(originDockId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Origin dock not found"));
        Dock destinationDock = dockRepository.findById(destinationDockId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Destination dock not found"));

        List<ServiceableSegmentProjection> segments =
                pointRepository.findServiceableSegmentsByRoute(routeId);
        if (segments.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No serviceable edges found for route");
        }

        Map<Long, Point> points = new LinkedHashMap<>();
        Map<Long, List<ServiceableSegmentProjection>> outgoing = new HashMap<>();
        for (ServiceableSegmentProjection segment : segments) {
            points.putIfAbsent(segment.originId(), point(segment.originId(),
                    segment.originLatitude(), segment.originLongitude()));
            points.putIfAbsent(segment.targetId(), point(segment.targetId(),
                    segment.targetLatitude(), segment.targetLongitude()));
            outgoing.computeIfAbsent(segment.originId(), ignored -> new ArrayList<>()).add(segment);
        }
        outgoing.values().forEach(edges -> edges.sort(Comparator.comparing(ServiceableSegmentProjection::sequence)));

        Point start = nearestPoint(originDock, points);
        Point end = nearestPoint(destinationDock, points);
        List<DockRouteResponse.Coordinate> coordinates = trace(
                routeId, start, end, originDock, destinationDock, outgoing, points, segments.size());

        return new DockRouteResponse(routeId, originDockId, destinationDockId, coordinates);
    }

    private List<DockRouteResponse.Coordinate> trace(
            String routeId,
            Point start,
            Point end,
            Dock originDock,
            Dock destinationDock,
            Map<Long, List<ServiceableSegmentProjection>> outgoing,
            Map<Long, Point> points,
            int segmentCount) {
        List<DockRouteResponse.Coordinate> path = new ArrayList<>();
        append(path, originDock.getLatitude(), originDock.getLongitude());
        append(path, start.getLatitude(), start.getLongitude());
        if (start.getId().equals(end.getId())) {
            append(path, destinationDock.getLatitude(), destinationDock.getLongitude());
            return sequence(path);
        }

        Long currentId = start.getId();
        Integer lastSequence = null;
        int maxSteps = Math.max(1, segmentCount * 2);
        for (int step = 0; step < maxSteps; step++) {
            ServiceableSegmentProjection next = nextSegment(outgoing.get(currentId), lastSequence);
            if (next == null) {
                break;
            }

            lastSequence = next.sequence();
            currentId = next.targetId();
            Point current = points.get(currentId);
            if (sameLocation(current, start)) {
                path.clear();
                append(path, originDock.getLatitude(), originDock.getLongitude());
                append(path, current.getLatitude(), current.getLongitude());
                continue;
            }

            append(path, current.getLatitude(), current.getLongitude());
            if (sameLocation(current, end)) {
                append(path, destinationDock.getLatitude(), destinationDock.getLongitude());
                return sequence(path);
            }
        }

        throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                "No serviceable path found between the docks for route " + routeId);
    }

    private ServiceableSegmentProjection nextSegment(
            List<ServiceableSegmentProjection> candidates, Integer lastSequence) {
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }
        if (lastSequence != null) {
            for (ServiceableSegmentProjection candidate : candidates) {
                if (candidate.sequence() > lastSequence) {
                    return candidate;
                }
            }
        }
        return candidates.get(0);
    }

    private Point nearestPoint(Dock dock, Map<Long, Point> points) {
        return points.values().stream()
                .min(Comparator.comparingDouble(point -> distanceSquared(
                        dock.getLatitude(), dock.getLongitude(), point.getLatitude(), point.getLongitude())))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No points found for route"));
    }

    private double distanceSquared(double lat1, double lon1, double lat2, double lon2) {
        double latitudeDifference = lat1 - lat2;
        double longitudeDifference = (lon1 - lon2) * Math.cos(Math.toRadians((lat1 + lat2) / 2));
        return latitudeDifference * latitudeDifference + longitudeDifference * longitudeDifference;
    }

    private boolean sameLocation(Point first, Point second) {
        return Double.compare(first.getLatitude(), second.getLatitude()) == 0
                && Double.compare(first.getLongitude(), second.getLongitude()) == 0;
    }

    private Point point(Long id, Double latitude, Double longitude) {
        Point point = new Point();
        point.setId(id);
        point.setLatitude(latitude);
        point.setLongitude(longitude);
        return point;
    }

    private void append(List<DockRouteResponse.Coordinate> path, double latitude, double longitude) {
        if (path.isEmpty()) {
            path.add(new DockRouteResponse.Coordinate(0, latitude, longitude));
            return;
        }
        DockRouteResponse.Coordinate last = path.get(path.size() - 1);
        if (Double.compare(last.latitude(), latitude) != 0
                || Double.compare(last.longitude(), longitude) != 0) {
            path.add(new DockRouteResponse.Coordinate(path.size(), latitude, longitude));
        }
    }

    private List<DockRouteResponse.Coordinate> sequence(List<DockRouteResponse.Coordinate> coordinates) {
        List<DockRouteResponse.Coordinate> sequenced = new ArrayList<>(coordinates.size());
        for (int index = 0; index < coordinates.size(); index++) {
            DockRouteResponse.Coordinate coordinate = coordinates.get(index);
            sequenced.add(new DockRouteResponse.Coordinate(index, coordinate.latitude(), coordinate.longitude()));
        }
        return List.copyOf(sequenced);
    }
}
