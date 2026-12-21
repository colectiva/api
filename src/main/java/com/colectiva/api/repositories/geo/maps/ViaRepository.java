package com.colectiva.api.repositories.geo.maps;

import com.colectiva.api.models.geo.maps.Via;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ViaRepository extends JpaRepository<Via, Long> {

    /**
     * Vías no borradas cuyo nombre en minúsculas coincide con el patrón LIKE q (escape: !).
     * "%" devuelve todas. ViaServiceImpl arma el patrón "%texto%" a partir de la búsqueda.
     */
    @Query("SELECT v FROM Via v WHERE v.deletedAt IS NULL AND (:q = '%' OR LOWER(v.name) LIKE :q ESCAPE '!')")
    Page<Via> search(@Param("q") String q, Pageable pageable);

}
