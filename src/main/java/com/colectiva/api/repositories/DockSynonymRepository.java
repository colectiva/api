package com.colectiva.api.repositories;

import com.colectiva.api.models.DockSynonym;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

@RepositoryRestResource(exported = false)
public interface DockSynonymRepository extends JpaRepository<DockSynonym, Long> {
    List<DockSynonym> findByDockIdOrderById(Long dockId);
    List<DockSynonym> findByDockIdInOrderById(Collection<Long> dockIds);
    Optional<DockSynonym> findByIdAndDockId(Long id, Long dockId);
}
