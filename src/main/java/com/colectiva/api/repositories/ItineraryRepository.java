package com.colectiva.api.repositories;

import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.projections.ItineraryProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.security.access.prepost.PreAuthorize;

@RepositoryRestResource(
        collectionResourceRel = "itineraries",
        path = "itineraries",
        excerptProjection = ItineraryProjection.class
)
public interface ItineraryRepository extends JpaRepository<Itinerary, Long> {

    @Override
    @PreAuthorize("hasAuthority('Itinerary.Manage')")
    <S extends Itinerary> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Itinerary.Delete')")
    void deleteById(Long id);

}