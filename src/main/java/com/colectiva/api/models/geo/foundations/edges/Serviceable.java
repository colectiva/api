package com.colectiva.api.models.geo.foundations.edges;

import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.RelationshipProperties;
import org.springframework.data.neo4j.core.schema.TargetNode;

@RelationshipProperties
public class Serviceable {

    @Id @GeneratedValue
    private Long id;
    private double distance;
    private String via;
    private String route;
    private int sequence;
    @TargetNode
    private Point targetNode;

    public Serviceable() {}

    public Long getId() { return this.id; }
    public void setId(Long id) { this.id = id; }

    public double getDistance() { return this.distance; }
    public void setDistance(double distance) { this.distance = distance; }

    public String getVia() { return this.via; }
    public void setVia(String via) { this.via = via; }

    public String getRoute() { return this.route; }
    public void setRoute(String route) { this.route = route; }

    public int getSequence() { return this.sequence; }
    public void setSequence(int sequence) { this.sequence = sequence; }

    @JsonIgnoreProperties({"navigableRoutes", "walkableRoutes", "serviceableRoutes"}) //, "publicTransportRoutes"})
    public Point getTargetNode() { return this.targetNode; }
    public void setTargetNode(Point node) { this.targetNode = node; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Serviceable s = (Serviceable) o;
        return id != null && id.equals(s.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }



}
