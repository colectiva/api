package com.colectiva.api.repositories.geo.basic;

import com.colectiva.api.models.geo.basic.Country;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface CountryRepository extends JpaRepository<Country, String> {

    Optional<Country> findByCode(String code);

    @Query("SELECT c FROM Country c WHERE c.active = true")
    Optional<Country> findActiveByCode(String code);

}
