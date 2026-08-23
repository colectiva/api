package com.colectiva.api.models.geo.foundations.nodes.dto;

import com.colectiva.api.models.geo.foundations.values.LocationRef;

public class PointCreationRequest {
    public double latitude;
    public double longitude;
    public LocationRef location;
    public long via;
}
