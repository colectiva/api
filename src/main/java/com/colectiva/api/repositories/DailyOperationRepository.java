package com.colectiva.api.repositories;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.DailyOperation;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.projections.DailyOperationProjection;
import com.colectiva.api.models.projections.RouteProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.util.Optional;

@RepositoryRestResource(
        collectionResourceRel = "dailyOperations",
        path = "dailyOperations",
        excerptProjection = DailyOperationProjection.class
)
public interface DailyOperationRepository extends JpaRepository<DailyOperation, Long> {


    Optional<DailyOperation> findByBranchIdAndOperationDate(Long branchId, LocalDate operationDate);

    @Override
    @PreAuthorize("hasAuthority('Departure.Manage')")
    <S extends DailyOperation> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Departure.Delete')")
    void deleteById(Long id);

    @Override
    @PreAuthorize("hasAuthority('Departure.Delete')")
    void delete(DailyOperation entity);


}