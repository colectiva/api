package com.colectiva.api.repositories;

import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.projections.ItineraryProjection;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Optional;

@RepositoryRestResource(
        collectionResourceRel = "itineraries",
        path = "itineraries",
        excerptProjection = ItineraryProjection.class
)
public interface ItineraryRepository extends JpaRepository<Itinerary, Long> {

    @EntityGraph(attributePaths = {"stopovers", "dock"})
    Optional<Itinerary> findWithDetailsById(Long id);

    @Override
    @PreAuthorize("hasAuthority('Itinerary.Manage')")
    <S extends Itinerary> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Itinerary.Delete')")
    void deleteById(Long id);

    @Override
    @PreAuthorize("hasAuthority('Itinerary.Delete')")
    void delete(Itinerary entity);

}