package com.colectiva.api.models.geo.foundations.values;

import java.util.UUID;

public class LocationRef {

    public enum Type {
        STATE, REGION
    }

    private final UUID id;
    private final Type type;

    public LocationRef(Type type, UUID id) {
        this.id = id;
        this.type = type;
    }

    public static LocationRef fromRegion(UUID id) {
        return new LocationRef(Type.REGION, id);
    }

    public static LocationRef fromState(UUID id) {
        return new LocationRef(Type.STATE, id);
    }

    public UUID getId() { return this.id; }
    public Type getType() { return this.type; }


}
