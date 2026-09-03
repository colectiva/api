package com.colectiva.api.repositories.geo.foundations.nodes;

import com.colectiva.api.models.geo.foundations.nodes.Point;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

public interface PointRepository extends Neo4jRepository<Point, Long> {

    /* @Override
    @Query("MATCH (p:POINT) RETURN p")
    List<Point> findAll(); //*/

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

}
