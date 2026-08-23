package com.colectiva.api.models.geo.maps;

import jakarta.persistence.*;

@Entity
@Table(name = "vias")
public class Via {
    
    private long id;
    private String name;
    private ViaCategory category;
    private boolean active;

    public Via() {}

    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE)
    public long getId() { return this.id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return this.name; }
    public void setName(String name) { this.name = name; }

    @Enumerated(EnumType.STRING)
    public ViaCategory getCategory() { return this.category; }
    public void setCategory(ViaCategory category) { this.category = category; }

    public boolean isActive() { return this.active; }
    public void setActive(boolean active) { this.active = active; }

}
