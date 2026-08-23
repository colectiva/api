package com.colectiva.api.models.geo.foundations.edges;

import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.RelationshipProperties;
import org.springframework.data.neo4j.core.schema.TargetNode;

import java.util.UUID;

@RelationshipProperties
public class Walkable {

    @Id @GeneratedValue
    private Long id;
    private double distance;
    private String walkway;
    @TargetNode
    private Point target;

    public Walkable() {}

    public Long getId() { return this.id; }
    public void setId(Long id) { this.id = id; }

    public double getDistance() { return this.distance; }
    public void setDistance(double distance) { this.distance = distance; }

    public String getWalkway() { return this.walkway; }
    public void setWalkway(String id) { this.walkway = id; }

    @JsonIgnoreProperties({"navigableRoutes", "walkableRoutes"})
    public Point getTarget() { return this.target; }
    public void setTarget(Point target) { this.target = target; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Walkable walkable = (Walkable) o;
        return id != null && id.equals(walkable.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

}
