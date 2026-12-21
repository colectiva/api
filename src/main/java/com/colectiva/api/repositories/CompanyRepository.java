package com.colectiva.api.repositories;
import com.colectiva.api.models.Company;
import com.colectiva.api.models.Itinerary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.security.access.prepost.PreAuthorize;

@RepositoryRestResource(collectionResourceRel = "companies", path = "companies")
public interface CompanyRepository extends JpaRepository<Company, Long> {

    @Override
    @PreAuthorize("hasAuthority('Company.Manage')")
    <S extends Company> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Company.Delete')")
    void deleteById(Long id);

    @Override
    @PreAuthorize("hasAuthority('Company.Delete')")
    void delete(Company entity);
}