package com.colectiva.api.models.geo.basic;

import jakarta.persistence.*;

@Entity
@Table(name = "regions")
public class Region {

    private String code;
    private String name;
    private State state;
    private boolean active;
    private Long version;

    public Region() {}

    @Id
    public String getCode() { return this.code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return this.name; }
    public void setName(String name) { this.name = name; }

    @ManyToOne
    @JoinColumn(nullable = false)
    public State getState() { return this.state; }
    public void setState(State state) { this.state = state; }

    public boolean isActive() { return this.active; }
    public void setActive(boolean active) { this.active = active; }

    @Version
    public Long getVersion() { return this.version; }
    public void setVersion(Long version) { this.version = version; }

}
