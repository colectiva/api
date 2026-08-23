package com.colectiva.api.models.geo.foundations.nodes;

import com.colectiva.api.models.geo.foundations.edges.Navigable;
import com.colectiva.api.models.geo.foundations.edges.Walkable;
import com.colectiva.api.models.geo.foundations.values.LocationRef;
import org.springframework.data.neo4j.core.schema.*;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Node("POINT")
public class Point {

    @Id @GeneratedValue
    private UUID id;
    private double latitude;
    private double longitude;
    private long via;
    private LocationRef location;
    @Relationship(type = "NAVIGABLE", direction = Relationship.Direction.OUTGOING)
    private Set<Navigable> navigableRoutes = new HashSet<>();
    @Relationship(type = "WALKABLE", direction = Relationship.Direction.OUTGOING)
    private Set<Walkable> walkableRoutes = new HashSet<>();

    public Point() {}

    public UUID getId() { return this.id; }
    public void setId(UUID id) { this.id = id; }

    public double getLatitude() { return this.latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return this.longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public long getVia() { return this.via; }
    public void setVia(long via) { this.via = via; }

    public LocationRef getLocation() { return this.location; }
    public void setLocation(LocationRef ref) { this.location = ref; }

    public Set<Navigable> getNavigableRoutes() { return navigableRoutes; }
    public void setNavigableRoutes(Set<Navigable> navigableRoutes) {
        this.navigableRoutes = navigableRoutes;
    }

    public Set<Walkable> getWalkableRoutes() { return walkableRoutes; }
    public void setWalkableRoutes(Set<Walkable> walkableRoutes) {
        this.walkableRoutes = walkableRoutes;
    }

}
