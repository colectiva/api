package com.colectiva.api.services.geo.foundations.nodes;

import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.colectiva.api.models.geo.foundations.nodes.dto.PointCreationRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PointService {

    Point create(PointCreationRequest request);
    List<Point> list();
    Page<Point> find(double latitude, double longitude, Pageable pageable);
    Optional<Point> findById(UUID id);
    Point getById(UUID id);
    Point edit(UUID id, PointCreationRequest request);
    void permanentlyDelete(UUID id);

}
