package com.colectiva.api.repositories.geo.foundations.nodes;

import com.colectiva.api.models.geo.foundations.edges.Navigable;
import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.colectiva.api.models.geo.foundations.nodes.PointProjection;
import com.colectiva.api.repositories.geo.foundations.nodes.ServiceableSegmentProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@RepositoryRestResource(excerptProjection = PointProjection.class)
public interface PointRepository extends Neo4jRepository<Point, Long> {

    /* @Override
    @Query("MATCH (p:POINT) RETURN p")
    List<Point> findAll(); //*/

    @Query("""
    MATCH (p:Point)
    WHERE EXISTS { (p)-[:SERVICEABLE {route: $routeId}]->() }
    WITH p
    OPTIONAL MATCH (p)-[r:SERVICEABLE]->(target:Point)
    WHERE r.route = $routeId
    RETURN p, collect(r), collect(target)
""")
    List<Point> bulkLoadOfRoute(@Param("routeId") String routeId);

    @Query("""
    MATCH (origin:Point)-[r:SERVICEABLE]->(target:Point)
    WHERE r.route = $routeId
      AND origin.latitude IS NOT NULL AND origin.longitude IS NOT NULL
      AND target.latitude IS NOT NULL AND target.longitude IS NOT NULL
    RETURN id(origin) AS originId,
           origin.latitude AS originLatitude,
           origin.longitude AS originLongitude,
           id(target) AS targetId,
           target.latitude AS targetLatitude,
           target.longitude AS targetLongitude,
           coalesce(r.sequence, 0) AS sequence
    ORDER BY r.sequence, id(r)
""")
    List<ServiceableSegmentProjection> findServiceableSegmentsByRoute(@Param("routeId") String routeId);

    @Query("MATCH ()-[r:WALKABLE]->() WHERE id(r) = $relId SET r.distance = $distance")
    void updateWalkableDistance(Long relId, Double distance);

    @Query("MATCH ()-[r:NAVIGABLE]->() WHERE id(r) = $relId SET r.distance = $distance")
    void updateNavigableDistance(Long relId, Double distance);

    @Query("MATCH ()-[r:NAVIGABLE]->() WHERE id(r) = $relId DELETE r")
    void deleteNavigable(@Param("relId") Long relId);

    @Query("MATCH ()-[r:WALKABLE]->() WHERE id(r) = $relId DELETE r")
    void deleteWalkable(@Param("relId") Long relId);

    @Query("MATCH ()-[r:SERVICEABLE]->() WHERE id(r) = $relId DELETE r")
    void deleteServiceable(@Param("relId") Long relId);

    @Query("""
    MATCH ()-[r:SERVICEABLE]->()
    WHERE r.sequence = $sequence
      AND (($route IS NULL AND r.route IS NULL) OR r.route = $route)
    RETURN count(r) > 0
""")
    boolean hasServiceableSequence(@Param("route") String route, @Param("sequence") int sequence);

    @Query("MATCH (p:Point {signature: $signature}) DETACH DELETE p")
    void deleteBySignature(@Param("signature") String signature);

    @Query("""
    MATCH (p:Point {signature: $signature})
    WHERE NOT id(p) IN $preservedIds
    DETACH DELETE p
""")
    void deleteBySignatureExceptIds(@Param("signature") String signature, @Param("preservedIds") List<Long> preservedIds);

    @Query("MATCH (p:Point) WHERE id(p) IN $ids RETURN p")
    List<Point> findPointsByIdsWithoutRelationships(@Param("ids") List<Long> ids);

    @Query("""
    MATCH (p:Point) 
    WHERE p.latitude <= $n AND p.latitude >= $s 
      AND p.longitude >= $w AND p.longitude <= $e 
    WITH p
    OPTIONAL MATCH (p)-[r:NAVIGABLE|WALKABLE]->(target:Point)
    RETURN p, collect(r), collect(target)
""")
    List<Point> findInArea(@Param("n") Double n, @Param("s") Double s, @Param("w") Double w, @Param("e") Double e);

    @Query("""
    MATCH (p:Point)
    WHERE ($via IS NULL AND $capacity IS NULL)
       OR EXISTS { 
           MATCH (p)-[r:NAVIGABLE|WALKABLE]->() 
           WHERE ($via IS NULL OR r.via = $via) 
             AND ($capacity IS NULL OR r.capacity <= $capacity) 
       }
    WITH p
    OPTIONAL MATCH (p)-[r:NAVIGABLE|WALKABLE]->(target:Point)
    RETURN p, collect(r), collect(target)
""")
    List<Point> findFiltered(@Param("via") String via, @Param("capacity") Integer capacity);

    @Query(
            value = """
            MATCH (p:POINT)
            WITH p, point.distance(
                point({latitude: p.latitude, longitude: p.longitude}),
                point({latitude: $latitude, longitude: $longitude})
            ) AS distance
            RETURN p
            ORDER BY distance ASC
            """,
            countQuery = "MATCH (p:POINT) RETURN count(p)"
    )
    Page<Point> findNearest(double latitude, double longitude, Pageable pageable);


    @Query("""
    MATCH (origin:Point), (target:Point)
    WHERE id(origin) = $originId AND id(target) = $targetId
    CREATE (origin)-[r:NAVIGABLE {distance: $distance, depth: $depth, capacity: $capacity, via: $via}]->(target)
""")
    void createNavigable(@Param("originId") Long originId, @Param("targetId") Long targetId,
                         @Param("distance") Double distance, @Param("depth") Double depth,
                         @Param("capacity") Integer capacity, @Param("via") String via);

    @Query("""
    MATCH (origin:Point), (target:Point)
    WHERE id(origin) = $originId AND id(target) = $targetId
    CREATE (origin)-[r:WALKABLE {distance: $distance, via: $via}]->(target)
""")
    void createWalkable(@Param("originId") Long originId, @Param("targetId") Long targetId,
                        @Param("distance") Double distance, @Param("via") String via);

    @Query("""
    MATCH (origin:Point), (target:Point)
    WHERE id(origin) = $originId AND id(target) = $targetId
    CREATE (origin)-[r:SERVICEABLE {distance: $distance, via: $via, route: $route, sequence: $sequence}]->(target)
""")
    void createServiceable(@Param("originId") Long originId, @Param("targetId") Long targetId,
                           @Param("distance") Double distance, @Param("via") String via,
                           @Param("route") String route, @Param("sequence") int sequence);

}
