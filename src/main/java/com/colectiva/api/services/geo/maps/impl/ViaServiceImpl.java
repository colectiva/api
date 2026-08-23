package com.colectiva.api.services.geo.maps.impl;

import com.colectiva.api.models.exceptions.ResourceNotFoundException;
import com.colectiva.api.models.geo.maps.Via;
import com.colectiva.api.models.geo.maps.dto.ViaCreationRequest;
import com.colectiva.api.repositories.geo.maps.ViaRepository;
import com.colectiva.api.services.geo.maps.ViaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class ViaServiceImpl implements ViaService {

    private final ViaRepository viaRepository;

    @Autowired
    public ViaServiceImpl(ViaRepository viaRepository) {
        this.viaRepository = viaRepository;
    }

    @Override
    public Optional<Via> findById(long id) {
        return viaRepository.findById(id);
    }

    @Override
    public Via getById(long id) throws ResourceNotFoundException {
        return findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(""));
    }

    @Override
    public Via create(ViaCreationRequest request) {
        var via = new Via();
        via.setName(request.name);
        via.setCategory(request.category);
        via.setActive(true);
        return viaRepository.save(via);
    }

    @Override
    public Page<Via> search(String q, Pageable pageable) {
        return viaRepository.search(q, pageable);
    }

    @Override
    public Via edit(long id, ViaCreationRequest request) {
        var via = getById(id);
        if(!via.isActive()) return via;
        via.setName(request.name);
        via.setCategory(request.category);
        return viaRepository.save(via);
    }

    @Override
    public void remove(long id) {
        var via = getById(id);
        if(via.isActive()) {
            via.setActive(false);
            viaRepository.save(via);
        }
    }

    @Override
    public Via restore(long id) {
        var via = getById(id);
        if(via.isActive()) return via;
        via.setActive(true);
        return viaRepository.save(via);
    }

}
