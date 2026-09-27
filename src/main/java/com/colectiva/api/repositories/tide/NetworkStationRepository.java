package com.colectiva.api.repositories.tide;

import com.colectiva.api.models.tide.NetworkStation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.rest.core.annotation.RestResource;
import org.springframework.stereotype.Repository;

import java.util.List;

@RepositoryRestResource(path="networkStations")
public interface NetworkStationRepository extends JpaRepository<NetworkStation, Long> {

    Page<NetworkStation> findByStationsToSync_SyncTrue(Pageable pageable);

    List<NetworkStation> findBySource_Id(@Param("sourceId") Long sourceId);

    @Override
    @RestResource(exported = false)
    <S extends NetworkStation> S save(S entity);

    @Override
    @RestResource(exported = false)
    <S extends NetworkStation> List<S> saveAll(Iterable<S> entities);

    @Override
    @RestResource(exported = false)
    void deleteById(Long id);

    @Override
    @RestResource(exported = false)
    void delete(NetworkStation entity);

    @Override
    @RestResource(exported = false)
    void deleteAll();

}
