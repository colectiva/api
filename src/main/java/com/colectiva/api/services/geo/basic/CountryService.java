package com.colectiva.api.services.geo.basic;

import com.colectiva.api.models.exceptions.ResourceAlreadyExistsException;
import com.colectiva.api.models.exceptions.ResourceNotFoundException;
import com.colectiva.api.models.geo.basic.Country;
import com.colectiva.api.models.geo.basic.dto.CountryRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public interface CountryService {

    Country create(CountryRequest request) throws ResourceAlreadyExistsException;
    Country edit(String code, CountryRequest request) throws ResourceNotFoundException;
    Country remove(String code) throws ResourceNotFoundException;
    Country restore(String code) throws ResourceNotFoundException;
    Optional<Country> findByCode(String code);
    Optional<Country> findAnyByCode(String code);
    Page<Country> find(Pageable pageable);

}
