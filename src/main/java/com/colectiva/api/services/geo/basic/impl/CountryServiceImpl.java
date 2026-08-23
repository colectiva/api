package com.colectiva.api.services.geo.basic.impl;

import com.colectiva.api.models.exceptions.ResourceAlreadyExistsException;
import com.colectiva.api.models.exceptions.ResourceNotFoundException;
import com.colectiva.api.models.geo.basic.Country;
import com.colectiva.api.models.geo.basic.dto.CountryRequest;
import com.colectiva.api.repositories.geo.basic.CountryRepository;
import com.colectiva.api.services.geo.basic.CountryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class CountryServiceImpl implements CountryService {

    private final CountryRepository countryRepository;

    @Autowired
    public CountryServiceImpl(CountryRepository countryRepository) {
        this.countryRepository = countryRepository;
    }

    @Override
    public Country create(CountryRequest request) throws ResourceAlreadyExistsException {
        if(findByCode(request.getCode()).isPresent()) {
            throw new ResourceAlreadyExistsException("");
        }
        var obj = new Country();
        obj.setCode(request.getCode());
        obj.setName(request.getName());
        obj.setActive(true);
        return countryRepository.save(obj);
    }

    @Override
    public Country edit(String code, CountryRequest request) {
        var obj = findByCode(code);
        if(obj.isEmpty()) {
            throw new ResourceNotFoundException("");
        }
        var data = obj.get();
        data.setName(request.getName());
        return countryRepository.save(data);
    }

    @Override
    public Country remove(String code) {
        var obj = findByCode(code);
        if(obj.isEmpty()) {
            throw new ResourceNotFoundException("");
        }
        var data = obj.get();
        data.setActive(false);
        return countryRepository.save(data);
    }

    @Override
    public Country restore(String code) {
        var obj = findAnyByCode(code);
        if(obj.isEmpty()) {
            throw new ResourceNotFoundException("");
        }
        var data = obj.get();
        data.setActive(true);
        return countryRepository.save(data);
    }

    @Override
    public Optional<Country> findByCode(String code) {
        return countryRepository.findActiveByCode(code);
    }

    @Override
    public Optional<Country> findAnyByCode(String code) {
        return countryRepository.findByCode(code);
    }

    @Override
    public Page<Country> find(Pageable pageable) {
        return countryRepository.findAll(pageable);
    }
}
