package com.colectiva.api.repositories;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.projections.DockProjection;
import com.colectiva.api.models.projections.ItineraryProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;

@RepositoryRestResource(
        collectionResourceRel = "docks",
        path = "docks",
        excerptProjection = DockProjection.class
)
public interface DockRepository extends JpaRepository<Dock, Long> {


    @Override
    @PreAuthorize("hasAuthority('Dock.Manage')")
    <S extends Dock> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Dock.Delete')")
    void deleteById(Long id);

    // /api/docks/search/findNearby?lat=X&lng=Y&page=0&size=5
    @Query(value = """
            SELECT dock.*
            FROM dock
            LEFT JOIN vias v ON v.id = dock.via_id AND v.deleted_at IS NULL
            WHERE dock.deleted_at IS NULL
              AND (
                    :q IS NULL
                    OR BTRIM(:q) = ''
                    OR NOT EXISTS (
                        SELECT 1
                        FROM regexp_split_to_table(LOWER(BTRIM(:q)), '\\s+') AS search_terms(term)
                        WHERE search_terms.term <> ''
                          AND LOWER(dock.name) NOT LIKE '%' || search_terms.term || '%'
                          AND LOWER(COALESCE(v.name, '')) NOT LIKE '%' || search_terms.term || '%'
                          AND NOT (
                              (
                                  search_terms.term IN ('rio', 'río', 'river')
                                  AND v.category = 'RIVER'
                              )
                              OR (
                                  search_terms.term = 'canal'
                                  AND v.category = 'CANAL'
                              )
                              OR (
                                  search_terms.term = 'arroyo'
                                  AND v.category = 'STREAM'
                              )
                          )
                    )
              )
            ORDER BY (6371 * acos(cos(radians(:lat)) * cos(radians(latitude)) * cos(radians(longitude) - radians(:lng)) + sin(radians(:lat)) * sin(radians(latitude))))
            """,
            countQuery = """
                    SELECT count(*)
                    FROM dock
                    LEFT JOIN vias v ON v.id = dock.via_id AND v.deleted_at IS NULL
                    WHERE dock.deleted_at IS NULL
                      AND (
                            :q IS NULL
                            OR BTRIM(:q) = ''
                            OR NOT EXISTS (
                                SELECT 1
                                FROM regexp_split_to_table(LOWER(BTRIM(:q)), '\\s+') AS search_terms(term)
                                WHERE search_terms.term <> ''
                                  AND LOWER(dock.name) NOT LIKE '%' || search_terms.term || '%'
                                  AND LOWER(COALESCE(v.name, '')) NOT LIKE '%' || search_terms.term || '%'
                                  AND NOT (
                                      (
                                          search_terms.term IN ('rio', 'río', 'river')
                                          AND v.category = 'RIVER'
                                      )
                                      OR (
                                          search_terms.term = 'canal'
                                          AND v.category = 'CANAL'
                                      )
                                      OR (
                                          search_terms.term = 'arroyo'
                                          AND v.category = 'STREAM'
                                      )
                                  )
                            )
                      )
                    """,
            nativeQuery = true)
    Page<Dock> findNearby(@Param("q") String q, @Param("lat") Double lat, @Param("lng") Double lng, Pageable pageable);

}