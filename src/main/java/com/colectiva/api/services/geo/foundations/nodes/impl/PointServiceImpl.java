package com.colectiva.api.services.geo.foundations.nodes.impl;

import com.colectiva.api.models.geo.foundations.edges.Navigable;
import com.colectiva.api.models.geo.foundations.edges.Walkable;
import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.colectiva.api.models.geo.foundations.nodes.dto.NewPointNavigableRequest;
import com.colectiva.api.models.geo.foundations.nodes.dto.NewPointWalkableRequest;
import com.colectiva.api.models.geo.foundations.nodes.dto.PointCreationRequest;
import com.colectiva.api.models.geo.foundations.nodes.dto.RouteCreationResult;
import com.colectiva.api.repositories.geo.foundations.nodes.PointRepository;
import com.colectiva.api.services.geo.foundations.nodes.PointService;
import com.colectiva.api.services.geo.maps.ViaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class PointServiceImpl implements PointService {

    private final PointRepository pointRepository;
    private final ViaService viaService;

    @Autowired
    public PointServiceImpl(PointRepository pointRepository, ViaService viaService) {
        this.pointRepository = pointRepository;
        this.viaService = viaService;
    }

    @Override
    @Transactional("neo4jTransactionManager")
    public List<Point> bulkLoad(NetworkLoadRequest request) {
        String signature = request.signature();
        if (signature != null && !signature.isBlank()) {
            pointRepository.deleteBySignature(signature);
        }
        Map<Long, Point> pointCache = new HashMap<>();

        // Guardar nodos, guardar en el map el nodo ya guardado, pero aosciado con el id viejo, local
        for (NetworkLoadRequest.NodeDto nodeDto : request.nodes()) {
            Point point = new Point();
            point.setLatitude(nodeDto.lat());
            point.setLongitude(nodeDto.lng());
            point.setSignature(signature);
            if(nodeDto.id() < 0) {
                pointCache.put(nodeDto.id(), pointRepository.save(point));
            } else {
                var pp = pointRepository.findById(nodeDto.id());
                pp.ifPresent(value -> pointCache.put(nodeDto.id(), value));
                if(pp.isEmpty()) {
                    pointCache.put(nodeDto.id(), pointRepository.save(point));
                }
            }
        }

        // Guardar cada arista referenciando el id del nodo nuevo usando los ids viejos como ref.
        for (NetworkLoadRequest.EdgeDto edgeDto : request.edges()) {

            Point origin = pointCache.computeIfAbsent(edgeDto.originId(),
                    id -> id > 0 ? pointRepository.findById(id).orElse(null) : null);

            Point target = pointCache.computeIfAbsent(edgeDto.targetId(),
                    id -> id > 0 ? pointRepository.findById(id).orElse(null) : null);

            if (origin != null && target != null) {
                if ("navigable".equalsIgnoreCase(edgeDto.type())) {
                    Navigable nav = new Navigable();
                    nav.setDistance(edgeDto.distance());
                    nav.setVia(edgeDto.via());
                    nav.setDepth(edgeDto.depth() != null ? edgeDto.depth() : 0);
                    nav.setCapacity(edgeDto.capacity() != null ? edgeDto.capacity() : 0);
                    nav.setTargetNode(target);

                    origin.getNavigableRoutes().add(nav);
                } else if ("walkable".equalsIgnoreCase(edgeDto.type())) {
                    Walkable walk = new Walkable();
                    walk.setDistance(edgeDto.distance());
                    walk.setVia(edgeDto.via());
                    walk.setTarget(target);

                    origin.getWalkableRoutes().add(walk);
                }
            }
        }

        return pointRepository.saveAll(pointCache.values());
    }

    @Override
    //@PreAuthorize("hasAuthority('Map.Editor')")
    @Transactional("neo4jTransactionManager")
    public Point create(PointCreationRequest request) {
        Point point = new Point();
        point.setLatitude(request.latitude);
        point.setLongitude(request.longitude);
        // /point.setLocation(request.location);
        return pointRepository.save(point);
    }

    @Override
    public List<Point> list() {
        return pointRepository.findAll();
    }

    @Override
    public List<Point> findFiltered(String via, Integer capacity) {
        return pointRepository.findFiltered(via, capacity);
    }

    @Override
    @Transactional("neo4jTransactionManager")
    public List<Point> findInArea(Double n, Double s, Double w, Double e) {
        return pointRepository.findInArea(n, s, w, e);
    }

    @Transactional("neo4jTransactionManager")
    @Override
    public Point addNavigableRoute(Long originId, Long targetId, double distance, String via, double depth, int capacity) {
        Point origin = getById(originId);
        Point target = getById(targetId);

        Navigable navigable = new Navigable();
        navigable.setDistance(distance);
        navigable.setVia(via);
        navigable.setDepth(depth);
        navigable.setCapacity(capacity);
        navigable.setTargetNode(target);

        origin.getNavigableRoutes().add(navigable);

        return pointRepository.save(origin);
    }

    @Transactional("neo4jTransactionManager")
    @Override
    public Point addWalkableRoute(Long originId, Long targetId, double distance, String via) {
        Point origin = getById(originId);
        Point target = getById(targetId);

        Walkable walkable = new Walkable();
        walkable.setDistance(distance);
        walkable.setVia(via);
        walkable.setTarget(target);

        origin.getWalkableRoutes().add(walkable);

        return pointRepository.save(origin);
    }


    @Transactional("neo4jTransactionManager")
    @Override
    public RouteCreationResult addNavigableRouteWithNewPoint(Long originId, NewPointNavigableRequest req) {
        Point origin = getById(originId);

        Point target = new Point();
        target.setLatitude(req.latitude());
        target.setLongitude(req.longitude());

        target = pointRepository.save(target);

        Navigable navigable = new Navigable();
        navigable.setDistance(req.distance());
        navigable.setVia(req.via());
        navigable.setDepth(req.depth());
        navigable.setCapacity(req.capacity());
        navigable.setTargetNode(target);

        origin.getNavigableRoutes().add(navigable);
        origin = pointRepository.save(origin);

        return new RouteCreationResult(origin, target);
    }

    @Transactional("neo4jTransactionManager")
    @Override
    public RouteCreationResult addWalkableRouteWithNewPoint(Long originId, NewPointWalkableRequest req) {
        Point origin = getById(originId);

        Point target = new Point();
        target.setLatitude(req.latitude());
        target.setLongitude(req.longitude());

        target = pointRepository.save(target);

        Walkable walkable = new Walkable();
        walkable.setDistance(req.distance());
        walkable.setVia(req.via());
        walkable.setTarget(target);

        origin.getWalkableRoutes().add(walkable);
        origin = pointRepository.save(origin);

        return new RouteCreationResult(origin, target);
    }

    @Override
    public Page<Point> find(double latitude, double longitude, Pageable pageable) {
        return pointRepository.findNearest(latitude, longitude, pageable);
    }

    @Override
    public Optional<Point> findById(Long id) {
        return pointRepository.findById(id);
    }

    @Override
    public Point getById(Long id) {
        return findById(id).orElseThrow(ResourceNotFoundException::new);
    }

    @Override
    @Transactional("neo4jTransactionManager")
    public Point edit(Long id, PointCreationRequest request) {
        var res = getById(id);
        // res.setLocation(request.location);
        res.setLongitude(request.longitude);
        res.setLatitude(request.latitude);
        return pointRepository.save(res);
    }

    @Override
    @Transactional("neo4jTransactionManager")
    public void permanentlyDelete(Long id) {
        pointRepository.deleteById(id);
    }

}
