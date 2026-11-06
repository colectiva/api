package com.colectiva.api.services.geo.foundations.nodes.impl;

import com.colectiva.api.models.geo.foundations.edges.Navigable;
import com.colectiva.api.models.geo.foundations.edges.Serviceable;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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
    public List<Point> bulkLoadOfRoute(String routeId) {
        return pointRepository.bulkLoadOfRoute(routeId);
    }

    @Override
    @Transactional("neo4jTransactionManager")
    public List<Point> bulkLoad(NetworkLoadRequest request) {
        String signature = request.signature();
        Set<Long> preservedPointIds = new HashSet<>();
        for (NetworkLoadRequest.NodeDto nodeDto : request.nodes()) {
            if (nodeDto.id() > 0) {
                preservedPointIds.add(nodeDto.id());
            }
        }
        for (NetworkLoadRequest.EdgeDto edgeDto : request.edges()) {
            if (edgeDto.originId() > 0) {
                preservedPointIds.add(edgeDto.originId());
            }
            if (edgeDto.targetId() > 0) {
                preservedPointIds.add(edgeDto.targetId());
            }
        }

        if (signature != null && !signature.isBlank()) {
            pointRepository.deleteBySignatureExceptIds(signature, List.copyOf(preservedPointIds));
        }
        validateServiceableSequences(request.edges().stream()
                .filter(this::isNewEdge)
                .toList(), request.routeId());

        // Mapea el ID del request (negativo o positivo) al ID real en Neo4j
        Map<Long, Long> idMap = new HashMap<>();

        // 1. Guardar los nodos nuevos (los que vienen con ID negativo) y registrar los positivos existentes
        for (NetworkLoadRequest.NodeDto nodeDto : request.nodes()) {
            if (nodeDto.id() < 0) {
                Point point = new Point();
                point.setLatitude(nodeDto.lat());
                point.setLongitude(nodeDto.lng());
                point.setSignature(signature);
                Point saved = pointRepository.save(point);
                idMap.put(nodeDto.id(), saved.getId());
            } else {
                // Si el nodo ya existe (positivo), su ID en la BD es él mismo
                idMap.put(nodeDto.id(), nodeDto.id());
            }
        }

        for (NetworkLoadRequest.EdgeDto edgeDto : request.edges()) {
            resolvePointId(edgeDto.originId(), idMap);
            resolvePointId(edgeDto.targetId(), idMap);
        }

        for (NetworkLoadRequest.EdgeDto edgeDto : request.edges()) {
            if (!isNewEdge(edgeDto) || "serviceable".equalsIgnoreCase(edgeDto.type())) {
                continue;
            }

            Long realOriginId = resolvePointId(edgeDto.originId(), idMap);
            Long realTargetId = resolvePointId(edgeDto.targetId(), idMap);

            if (realOriginId != null && realTargetId != null) {
                if ("navigable".equalsIgnoreCase(edgeDto.type())) {
                    pointRepository.createNavigable(
                            realOriginId, realTargetId,
                            edgeDto.distance(),
                            edgeDto.depth() != null ? edgeDto.depth() : 0.0,
                            edgeDto.capacity() != null ? edgeDto.capacity() : 0,
                            edgeDto.via()
                    );
                } else if ("walkable".equalsIgnoreCase(edgeDto.type())) {
                    pointRepository.createWalkable(
                            realOriginId, realTargetId,
                            edgeDto.distance(),
                            edgeDto.via()
                    );
                }
            }
        }

        for (NetworkLoadRequest.EdgeDto edgeDto : request.edges()) {
            if (!isNewEdge(edgeDto) || !"serviceable".equalsIgnoreCase(edgeDto.type())) {
                continue;
            }

            Long realOriginId = resolvePointId(edgeDto.originId(), idMap);
            Long realTargetId = resolvePointId(edgeDto.targetId(), idMap);

            if (realOriginId == null || realTargetId == null) {
                throw new IllegalArgumentException(
                        "Could not create SERVICEABLE edge " + edgeDto.originId() + " -> " + edgeDto.targetId()
                                + ": endpoint node was not found in the request."
                );
            }

            pointRepository.createServiceable(
                    realOriginId, realTargetId,
                    edgeDto.distance() != null ? edgeDto.distance() : 0.0,
                    edgeDto.via(),
                    request.routeId(),
                    edgeDto.sequence()
            );
        }

        // Avoid hydrating the full graph: cycles between points can overflow SDN's mapper.
        List<Long> allRealIds = idMap.values().stream().distinct().toList();
        return pointRepository.findPointsByIdsWithoutRelationships(allRealIds);
    }

    private boolean isNewEdge(NetworkLoadRequest.EdgeDto edgeDto) {
        return edgeDto.id() != null && edgeDto.id() < 0;
    }

    private Long resolvePointId(Long requestedId, Map<Long, Long> idMap) {
        Long realId = idMap.get(requestedId);
        if (realId == null && requestedId > 0) {
            idMap.put(requestedId, requestedId);
            return requestedId;
        }
        return realId;
    }

    @Transactional("neo4jTransactionManager")
    public List<Point> bulkLoad3(NetworkLoadRequest request) {
        String signature = request.signature();
        if (signature != null && !signature.isBlank()) {
            pointRepository.deleteBySignature(signature);
        }
        validateServiceableSequences(request.edges(), request.routeId());

        // Mapea el ID del request (sea negativo temporal o positivo real) al ID real en Neo4j
        Map<Long, Long> idMap = new HashMap<>();

        // 1. Guardar nodos nuevos (negativos) y registrar los reales. Los positivos ya existen en la BD.
        for (NetworkLoadRequest.NodeDto nodeDto : request.nodes()) {
            if (nodeDto.id() < 0) {
                Point point = new Point();
                point.setLatitude(nodeDto.lat());
                point.setLongitude(nodeDto.lng());
                point.setSignature(signature);
                Point saved = pointRepository.save(point);
                idMap.put(nodeDto.id(), saved.getId());
            } else {
                idMap.put(nodeDto.id(), nodeDto.id());
            }
        }

        // 2. Crear las aristas directamente por ID usando Cypher (Cero mapeo de objetos en memoria)
        for (NetworkLoadRequest.EdgeDto edgeDto : request.edges()) {
            Long realOriginId = idMap.get(edgeDto.originId());
            Long realTargetId = idMap.get(edgeDto.targetId());

            if (realOriginId != null && realTargetId != null) {
                if ("navigable".equalsIgnoreCase(edgeDto.type())) {
                    pointRepository.createNavigable(
                            realOriginId, realTargetId,
                            edgeDto.distance(),
                            edgeDto.depth() != null ? edgeDto.depth() : 0.0,
                            edgeDto.capacity() != null ? edgeDto.capacity() : 0,
                            edgeDto.via()
                    );
                } else if ("walkable".equalsIgnoreCase(edgeDto.type())) {
                    pointRepository.createWalkable(
                            realOriginId, realTargetId,
                            edgeDto.distance(),
                            edgeDto.via()
                    );
                } else if ("serviceable".equalsIgnoreCase(edgeDto.type())) {
                    pointRepository.createServiceable(
                            realOriginId, realTargetId,
                            edgeDto.distance() != null ? edgeDto.distance() : 0.0,
                            edgeDto.via(),
                            request.routeId(),
                            edgeDto.sequence()
                    );
                }
            }
        }

        // Retornamos los puntos procesados sin riesgo de recursión
        List<Long> allRealIds = idMap.values().stream().distinct().toList();
        return pointRepository.findAllById(allRealIds);
    }

    @Transactional("neo4jTransactionManager")
    public List<Point> bulkLoad2(NetworkLoadRequest request) {
        String signature = request.signature();
        if (signature != null && !signature.isBlank()) {
            pointRepository.deleteBySignature(signature);
        }
        validateServiceableSequences(request.edges(), request.routeId());
        Map<Long, Point> pointCache = new HashMap<>();

        // 1. Guardar o recuperar todos los nodos primero
        for (NetworkLoadRequest.NodeDto nodeDto : request.nodes()) {
            Point point = new Point();
            point.setLatitude(nodeDto.lat());
            point.setLongitude(nodeDto.lng());
            point.setSignature(signature);

            Point savedPoint;
            if (nodeDto.id() < 0) {
                savedPoint = pointRepository.save(point);
            } else {
                savedPoint = pointRepository.findById(nodeDto.id()).orElseGet(() -> pointRepository.save(point));
            }
            pointCache.put(nodeDto.id(), savedPoint);
        }

        // 2. Crear las aristas directamente mediante Cypher (evita el cascade save y el StackOverflow)
        for (NetworkLoadRequest.EdgeDto edgeDto : request.edges()) {
            Point origin = pointCache.computeIfAbsent(edgeDto.originId(),
                    id -> id > 0 ? pointRepository.findById(id).orElse(null) : null);

            Point target = pointCache.computeIfAbsent(edgeDto.targetId(),
                    id -> id > 0 ? pointRepository.findById(id).orElse(null) : null);

            if (origin != null && target != null) {
                if ("navigable".equalsIgnoreCase(edgeDto.type())) {
                    pointRepository.createNavigable(
                            origin.getId(), target.getId(),
                            edgeDto.distance(),
                            edgeDto.depth() != null ? edgeDto.depth() : 0.0,
                            edgeDto.capacity() != null ? edgeDto.capacity() : 0,
                            edgeDto.via()
                    );
                } else if ("walkable".equalsIgnoreCase(edgeDto.type())) {
                    pointRepository.createWalkable(
                            origin.getId(), target.getId(),
                            edgeDto.distance(),
                            edgeDto.via()
                    );
                } else if ("serviceable".equalsIgnoreCase(edgeDto.type())) {
                    pointRepository.createServiceable(
                            origin.getId(), target.getId(),
                            edgeDto.distance() != null ? edgeDto.distance() : 0.0,
                            edgeDto.via(),
                            request.routeId(),
                            edgeDto.sequence()
                    );
                }
            }
        }

        // Retornamos los puntos actualizados
        return pointRepository.findAllById(pointCache.values().stream().map(Point::getId).toList());
    }

    @Transactional("neo4jTransactionManager")
    public List<Point> bulkLoadNewOld(NetworkLoadRequest request) {
        String signature = request.signature();
        if (signature != null && !signature.isBlank()) {
            pointRepository.deleteBySignature(signature);
        }
        validateServiceableSequences(request.edges(), request.routeId());
        Map<Long, Point> pointCache = new HashMap<>();

        // 1. Guardar o recuperar todos los nodos primero
        for (NetworkLoadRequest.NodeDto nodeDto : request.nodes()) {
            Point point = new Point();
            point.setLatitude(nodeDto.lat());
            point.setLongitude(nodeDto.lng());
            point.setSignature(signature);

            Point savedPoint;
            if (nodeDto.id() < 0) {
                savedPoint = pointRepository.save(point);
            } else {
                savedPoint = pointRepository.findById(nodeDto.id()).orElseGet(() -> pointRepository.save(point));
            }
            pointCache.put(nodeDto.id(), savedPoint);
        }

        // 2. Crear las aristas directamente mediante Cypher (evita el cascade save y el StackOverflow)
        for (NetworkLoadRequest.EdgeDto edgeDto : request.edges()) {
            Point origin = pointCache.computeIfAbsent(edgeDto.originId(),
                    id -> id > 0 ? pointRepository.findById(id).orElse(null) : null);

            Point target = pointCache.computeIfAbsent(edgeDto.targetId(),
                    id -> id > 0 ? pointRepository.findById(id).orElse(null) : null);

            if (origin != null && target != null) {
                if ("navigable".equalsIgnoreCase(edgeDto.type())) {
                    pointRepository.createNavigable(
                            origin.getId(), target.getId(),
                            edgeDto.distance(),
                            edgeDto.depth() != null ? edgeDto.depth() : 0.0,
                            edgeDto.capacity() != null ? edgeDto.capacity() : 0,
                            edgeDto.via()
                    );
                } else if ("walkable".equalsIgnoreCase(edgeDto.type())) {
                    pointRepository.createWalkable(
                            origin.getId(), target.getId(),
                            edgeDto.distance(),
                            edgeDto.via()
                    );
                } else if ("serviceable".equalsIgnoreCase(edgeDto.type())) {
                    pointRepository.createServiceable(
                            origin.getId(), target.getId(),
                            edgeDto.distance() != null ? edgeDto.distance() : 0.0,
                            edgeDto.via(),
                            request.routeId(),
                            edgeDto.sequence()
                    );
                }
            }
        }

        // Retornamos los puntos actualizados
        return pointRepository.findAllById(pointCache.values().stream().map(Point::getId).toList());
    }

    @Transactional("neo4jTransactionManager")
    public List<Point> bulkLoadOld(NetworkLoadRequest request) {
        String signature = request.signature();
        if (signature != null && !signature.isBlank()) {
            pointRepository.deleteBySignature(signature);
        }
        validateServiceableSequences(request.edges(), request.routeId());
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
                } else if ("serviceable".equalsIgnoreCase(edgeDto.type())) {
                    Serviceable s = new Serviceable();
                    s.setDistance(edgeDto.distance() != null ? edgeDto.distance() : 0.0);
                    s.setVia(edgeDto.via());
                    s.setRoute(request.routeId());
                    s.setSequence(edgeDto.sequence());
                    s.setTargetNode(target);

                    origin.getServiceableRoutes().add(s);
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

    @Transactional("neo4jTransactionManager") @Override
    public Point addServiceableRoute(Long originId, Long targetId, double distance, String via, String route, int sequence) {
        validateServiceableSequence(route, sequence);
        Point origin = getById(originId);
        Point target = getById(targetId);

        Serviceable s = new Serviceable();
        s.setDistance(distance);
        s.setVia(via);
        s.setRoute(route);
        s.setSequence(sequence);
        s.setTargetNode(target);

        origin.getServiceableRoutes().add(s);

        return pointRepository.save(origin);
    }

    private void validateServiceableSequences(List<NetworkLoadRequest.EdgeDto> edges, String route) {
        Set<RouteSequence> sequences = new HashSet<>();
        for (NetworkLoadRequest.EdgeDto edge : edges) {
            if (!"serviceable".equalsIgnoreCase(edge.type())) {
                continue;
            }

            RouteSequence routeSequence = new RouteSequence(route, edge.sequence());
            if (!sequences.add(routeSequence)) {
                throw duplicateServiceableSequence(route, edge.sequence());
            }
            validateServiceableSequence(route, edge.sequence());
        }
    }

    private void validateServiceableSequence(String route, int sequence) {
        if (pointRepository.hasServiceableSequence(route, sequence)) {
            throw duplicateServiceableSequence(route, sequence);
        }
    }

    private IllegalArgumentException duplicateServiceableSequence(String route, int sequence) {
        return new IllegalArgumentException(
                "A serviceable edge with sequence " + sequence
                        + " already exists for route " + route
        );
    }

    private record RouteSequence(String route, int sequence) {}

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
