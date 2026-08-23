package com.colectiva.api.repositories;
import com.colectiva.api.models.Stopover;
import com.colectiva.api.models.projections.StopoverProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import java.util.List;

@RepositoryRestResource(
        collectionResourceRel = "stopovers",
        path = "stopovers",
        excerptProjection = StopoverProjection.class)
public interface StopoverRepository extends JpaRepository<Stopover, Long> {

    // Esto expone tu filtro en: /api/stopovers/search/findByItineraryIdOrderByDistanceAsc?itineraryId=1
    List<Stopover> findByItineraryIdOrderByDistanceAsc(@Param("itineraryId") Long itineraryId);
}