package com.colectiva.api.models.geo.basic;

import jakarta.persistence.*;

@Entity
@Table(name="states")
public class State {

    private String code;
    private String name;
    private Country country;
    private boolean active;
    private Long version;

    public State() {}

    @Id
    public String getCode() { return this.code; }
    public void setCode(String code) { this.code = code; }

    @ManyToOne
    @JoinColumn(nullable = false)
    public Country getCountry() { return this.country; }
    public void setCountry(Country country) { this.country = country; }

    public String getName() { return this.name; }
    public void setName(String name) { this.name = name; }

    public boolean isActive() { return this.active; }
    public void setActive(boolean active) { this.active = active; }

    @Version
    public Long getVersion() { return this.version; }
    public void setVersion(Long version) { this.version = version; }

}
