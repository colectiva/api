package com.colectiva.api.repositories;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.projections.DockProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.security.access.prepost.PreAuthorize;

@RepositoryRestResource(collectionResourceRel = "docks", path = "docks", excerptProjection = DockProjection.class)
public interface DockRepository extends JpaRepository<Dock, Long> {
    @Override
    @PreAuthorize("hasAuthority('Dock.Manage')")
    <S extends Dock> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Dock.Delete')")
    void deleteById(Long id);

    @Override
    @PreAuthorize("hasAuthority('Dock.Delete')")
    void delete(Dock entity);

    String NORMALIZED_QUERY = "regexp_replace(normalize(lower(btrim(:q)), NFD), U&'[\\0300-\\036f]', '', 'g')";
    String NORMALIZED_DOCK = "regexp_replace(normalize(lower(dock.name), NFD), U&'[\\0300-\\036f]', '', 'g')";
    String NORMALIZED_VIA = "regexp_replace(normalize(lower(coalesce(v.name, '')), NFD), U&'[\\0300-\\036f]', '', 'g')";
    String NORMALIZED_SYNONYM = "regexp_replace(normalize(lower(ds.synonym), NFD), U&'[\\0300-\\036f]', '', 'g')";
    String SEARCH_FILTER = """
            FROM dock
            LEFT JOIN vias v ON v.id = dock.via_id AND v.deleted_at IS NULL
            WHERE dock.deleted_at IS NULL
              AND (:q IS NULL OR BTRIM(:q) = '' OR NOT EXISTS (
                  SELECT 1 FROM regexp_split_to_table(
            """ + NORMALIZED_QUERY + """
                  , '\\s+') AS search_terms(term)
                  WHERE search_terms.term <> ''
                    AND\s""" + NORMALIZED_DOCK + " NOT LIKE '%' || search_terms.term || '%'\n"
            + " AND " + NORMALIZED_VIA + " NOT LIKE '%' || search_terms.term || '%'\n"
            + """
                    AND NOT EXISTS (
                        SELECT 1 FROM dock_synonyms ds
                        WHERE ds.dock_id = dock.id AND
            """ + NORMALIZED_SYNONYM + " LIKE '%' || search_terms.term || '%')\n"
            + """
                    AND NOT (
                        (search_terms.term IN ('rio', 'river') AND coalesce(v.category, '') = 'RIVER')
                        OR (search_terms.term = 'canal' AND coalesce(v.category, '') = 'CANAL')
                        OR (search_terms.term = 'arroyo' AND coalesce(v.category, '') = 'STREAM')
                    )
              ))
            """;

    @Query(value = "SELECT dock.* " + SEARCH_FILTER + """
            ORDER BY (6371 * acos(cos(radians(:lat)) * cos(radians(latitude)) * cos(radians(longitude) - radians(:lng)) + sin(radians(:lat)) * sin(radians(latitude))))
            """,
            countQuery = "SELECT count(*) " + SEARCH_FILTER,
            nativeQuery = true)
    Page<Dock> findNearby(@Param("q") String q, @Param("lat") Double lat, @Param("lng") Double lng, Pageable pageable);
}
