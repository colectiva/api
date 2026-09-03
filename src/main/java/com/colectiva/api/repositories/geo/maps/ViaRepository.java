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

    @Query("SELECT v FROM Via v WHERE v.name LIKE :q AND v.deletedAt IS NULL")
    Page<Via> search(@Param("q") String q, Pageable pageable);

}
