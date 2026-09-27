package com.colectiva.api.repositories.tide;

import com.colectiva.api.models.tide.NetworkSource;
import com.colectiva.api.models.tide.NetworkStation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.rest.core.annotation.RestResource;
import org.springframework.stereotype.Repository;

import java.util.List;

@RepositoryRestResource(path="networkSources")
public interface NetworkSourceRepository extends JpaRepository<NetworkSource, Long> {




    @Override
    @RestResource(exported = false)
    <S extends NetworkSource> S save(S entity);

    @Override
    @RestResource(exported = false)
    <S extends NetworkSource> List<S> saveAll(Iterable<S> entities);

    @Override
    @RestResource(exported = false)
    void deleteById(Long id);

    @Override
    @RestResource(exported = false)
    void delete(NetworkSource entity);

    @Override
    @RestResource(exported = false)
    void deleteAll();

}

