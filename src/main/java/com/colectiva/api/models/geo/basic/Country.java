package com.colectiva.api.models.geo.basic;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name="countries")
public class Country {

    private String code;
    private String name;
    private boolean active;
    private Long version;

    public Country() {}

    @Id
    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }


    @Version
    public Long getVersion() { return this.version; }
    public void setVersion(Long version) { this.version = version; }
}
