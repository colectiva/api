package com.colectiva.api.services.geo.foundations.nodes;

import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.colectiva.api.models.geo.foundations.nodes.dto.NewPointNavigableRequest;
import com.colectiva.api.models.geo.foundations.nodes.dto.NewPointWalkableRequest;
import com.colectiva.api.models.geo.foundations.nodes.dto.PointCreationRequest;
import com.colectiva.api.models.geo.foundations.nodes.dto.RouteCreationResult;
import com.colectiva.api.services.geo.foundations.nodes.impl.NetworkLoadRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface PointService {

    Point create(PointCreationRequest request);
    List<Point> list();

    List<Point> findFiltered(String via, Integer capacity);

    @Transactional("neo4jTransactionManager")
    Point addNavigableRoute(Long originId, Long targetId, double distance, String via, double depth, int capacity);

    @Transactional("neo4jTransactionManager")
    RouteCreationResult addNavigableRouteWithNewPoint(Long originId, NewPointNavigableRequest req);

    @Transactional("neo4jTransactionManager")
    Point addWalkableRoute(Long originId, Long targetId, double distance, String via);



    @Transactional("neo4jTransactionManager")
    Point addServiceableRoute(Long originId, Long targetId, double distance, String via, String route, int sequence);

    @Transactional("neo4jTransactionManager")
    RouteCreationResult addWalkableRouteWithNewPoint(Long originId, NewPointWalkableRequest req);

    @Transactional("neo4jTransactionManager")
    List<Point> bulkLoadOfRoute(String routeId);

    @Transactional("neo4jTransactionManager")
    List<Point> bulkLoad(NetworkLoadRequest request);

    @Transactional("neo4jTransactionManager")
    List<Point> findInArea(Double n, Double s, Double w, Double e);

    Page<Point> find(double latitude, double longitude, Pageable pageable);
    Optional<Point> findById(Long id);
    Point getById(Long id);
    Point edit(Long id, PointCreationRequest request);
    void permanentlyDelete(Long id);

}
