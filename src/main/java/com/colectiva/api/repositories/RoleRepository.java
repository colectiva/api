package com.colectiva.api.repositories;

import com.colectiva.api.models.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Optional;

@RepositoryRestResource(exported = false)
public interface RoleRepository extends JpaRepository<Role, Long> {

    @Override
    @PreAuthorize("hasAuthority('Role.Manage')")
    <S extends Role> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Role.Manage')")
    void deleteById(Long id);

    Optional<Role> findByName(String name);
}