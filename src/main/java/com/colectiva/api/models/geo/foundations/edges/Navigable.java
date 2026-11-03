package com.colectiva.api.models.geo.foundations.edges;

import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.RelationshipProperties;
import org.springframework.data.neo4j.core.schema.TargetNode;

import java.util.UUID;

@RelationshipProperties
public class Navigable {

    @Id @GeneratedValue
    private Long id;
    private double distance;
    private int capacity;
    private double width;
    private double depth;
    private String via;
    @TargetNode
    private Point targetNode;

    public Navigable() {}

    public Long getId() { return this.id; }
    public void setId(Long id) { this.id = id; }

    public double getDistance() { return this.distance; }
    public void setDistance(double distance) { this.distance = distance; }

    public int getCapacity() {
        return this.capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public double getWidth() { return this.width; }
    public void setWidth(double width) { this.width = width; }

    public double getDepth() { return this.depth; }
    public void setDepth(double depth) { this.depth = depth; }

    public String getVia() { return this.via; }
    public void setVia(String via) { this.via = via; }

    @JsonIgnoreProperties({"navigableRoutes", "walkableRoutes", "serviceableRoutes"}) //, "publicTransportRoutes"})
    public Point getTargetNode() { return this.targetNode; }
    public void setTargetNode(Point node) { this.targetNode = node; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Navigable navigable = (Navigable) o;
        return id != null && id.equals(navigable.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

}
