package com.colectiva.api.repositories;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.projections.BranchProjection;
import com.colectiva.api.models.projections.RouteProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.rest.core.annotation.RestResource;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RepositoryRestResource(
        collectionResourceRel = "branches",
        path = "branches",
        excerptProjection = BranchProjection.class
)
public interface BranchRepository extends JpaRepository<Branch, Long> {

    @RestResource(path = "byDay")
    @Query(value = "SELECT * FROM branch b " +
            "WHERE b.availability LIKE CONCAT('%', :day, '%') " +
            "AND b.deleted_at IS NULL " +
            "ORDER BY (b.departure_time - INTERVAL '3 hours')::time ASC",
            nativeQuery = true)
    List<Branch> findByDay(@Param("day") String day);

    @Override
    @PreAuthorize("hasAuthority('Branch.Manage')")
    <S extends Branch> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Branch.Delete')")
    void deleteById(Long id);

    @Override
    @PreAuthorize("hasAuthority('Branch.Delete')")
    void delete(Branch entity);


}