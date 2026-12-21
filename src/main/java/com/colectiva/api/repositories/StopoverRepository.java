package com.colectiva.api.repositories;
import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.Stopover;
import com.colectiva.api.models.projections.StopoverProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.rest.core.annotation.RestResource;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RepositoryRestResource(
        collectionResourceRel = "stopovers",
        path = "stopovers",
        excerptProjection = StopoverProjection.class)
public interface StopoverRepository extends JpaRepository<Stopover, Long> {


    @Override
    @PreAuthorize("hasAuthority('Stopover.Manage')")
    <S extends Stopover> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Stopover.Manage')")
    void deleteById(Long id);

    @Override
    @PreAuthorize("hasAuthority('Stopover.Manage')")
    void delete(Stopover entity);

    // Esto expone tu filtro en: /api/stopovers/search/findByItineraryIdOrderByDistanceAsc?itineraryId=1
    List<Stopover> findByItineraryIdOrderByDistanceAsc(@Param("itineraryId") Long itineraryId);

    @RestResource(exported = false)
    List<Stopover> findByItineraryIdAndDistanceGreaterThanEqual(Long itineraryId, Integer distance);

    @RestResource(exported = false)
    List<Stopover> findByItineraryIdAndDistanceLessThanEqual(Long itineraryId, Integer distance);

}