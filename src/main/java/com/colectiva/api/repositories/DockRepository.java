package com.colectiva.api.repositories;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalTime;
import java.util.List;

@RepositoryRestResource(collectionResourceRel = "docks", path = "docks")
public interface DockRepository extends JpaRepository<Dock, Long> {


    @Override
    @PreAuthorize("hasAuthority('Dock.Manage')")
    <S extends Dock> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Dock.Delete')")
    void deleteById(Long id);

    // Spring Data REST expone esto en: /api/docks/search/findNearby?lat=X&lng=Y&page=0&size=5
    @Query(value = "SELECT * FROM dock WHERE deleted_at IS NULL ORDER BY (6371 * acos(cos(radians(:lat)) * cos(radians(latitude)) * cos(radians(longitude) - radians(:lng)) + sin(radians(:lat)) * sin(radians(latitude))))",
            countQuery = "SELECT count(*) FROM dock WHERE deleted_at IS NULL",
            nativeQuery = true)
    Page<Dock> findNearby(@Param("lat") Double lat, @Param("lng") Double lng, Pageable pageable);

}