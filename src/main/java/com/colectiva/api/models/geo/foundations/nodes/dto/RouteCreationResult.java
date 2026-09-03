package com.colectiva.api.models.geo.foundations.nodes.dto;

import com.colectiva.api.models.geo.foundations.nodes.Point;

public record RouteCreationResult(Point origin, Point target) {}
