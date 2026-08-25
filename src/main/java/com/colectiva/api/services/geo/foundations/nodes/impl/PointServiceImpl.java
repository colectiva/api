package com.colectiva.api.services.geo.foundations.nodes.impl;

import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.colectiva.api.models.geo.foundations.nodes.dto.PointCreationRequest;
import com.colectiva.api.repositories.geo.foundations.nodes.PointRepository;
import com.colectiva.api.services.geo.foundations.nodes.PointService;
import com.colectiva.api.services.geo.maps.ViaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PointServiceImpl implements PointService {

    private final PointRepository pointRepository;
    private final ViaService viaService;

    @Autowired
    public PointServiceImpl(PointRepository pointRepository, ViaService viaService) {
        this.pointRepository = pointRepository;
        this.viaService = viaService;
    }

    @Override
    @PreAuthorize("hasAuthority('Map.Editor')")
    public Point create(PointCreationRequest request) {
        Point point = new Point();
        point.setLatitude(request.latitude);
        point.setLongitude(request.longitude);
        point.setVia(viaService.getById(request.via).getId());
        point.setLocation(request.location);
        return pointRepository.save(point);
    }

    @Override
    public List<Point> list() {
        return pointRepository.findAll();
    }

    @Override
    public Page<Point> find(double latitude, double longitude, Pageable pageable) {
        return pointRepository.findNearest(latitude, longitude, pageable);
    }

    @Override
    public Optional<Point> findById(UUID id) {
        return pointRepository.findById(id);
    }

    @Override
    public Point getById(UUID id) {
        return findById(id).orElseThrow(ResourceNotFoundException::new);
    }

    @Override
    public Point edit(UUID id, PointCreationRequest request) {
        var res = getById(id);
        res.setLocation(request.location);
        res.setLongitude(request.longitude);
        res.setVia(viaService.getById(request.via).getId());
        return pointRepository.save(res);
    }

    @Override
    public void permanentlyDelete(UUID id) {
        pointRepository.deleteById(id);
    }

}
