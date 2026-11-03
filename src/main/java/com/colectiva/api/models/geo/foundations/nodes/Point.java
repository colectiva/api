package com.colectiva.api.models.geo.foundations.nodes;

import com.colectiva.api.models.geo.foundations.edges.Navigable;
import com.colectiva.api.models.geo.foundations.edges.Serviceable;
import com.colectiva.api.models.geo.foundations.edges.Walkable;
import com.colectiva.api.models.geo.foundations.values.LocationRef;
import jakarta.annotation.Nullable;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.neo4j.core.schema.*;
import org.springframework.data.rest.core.config.Projection;

import java.util.HashSet;
import java.util.Set;

@Setter
@Getter
@Node("Point")
public class Point {

    @Id @GeneratedValue
    private Long id;
    @Property("latitude")
    private Double latitude;
    @Property("longitude")
    private Double longitude;
    //private LocationRef location;
    @Relationship(type = "NAVIGABLE", direction = Relationship.Direction.OUTGOING)
    private Set<Navigable> navigableRoutes = new HashSet<>();
    // */
    @Relationship(type = "WALKABLE", direction = Relationship.Direction.OUTGOING)
    private Set<Walkable> walkableRoutes = new HashSet<>(); //*/

    @Relationship(type = "SERVICEABLE", direction = Relationship.Direction.OUTGOING)
    private Set<Serviceable> serviceableRoutes = new HashSet<>();

    @Property("signature")
    private String signature;

    public Point() {}

}
