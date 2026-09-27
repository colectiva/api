package com.colectiva.api.repositories.tide;

import com.colectiva.api.models.tide.StationsToSync;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StationsToSyncRepository extends JpaRepository<StationsToSync, Long> {
    List<StationsToSync> findBySyncTrue();

}
