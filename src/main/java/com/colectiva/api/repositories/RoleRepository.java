package com.colectiva.api.repositories;

import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    @Override
    @PreAuthorize("hasAuthority('Role.Manage')")
    <S extends Role> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Role.Manage')")
    void deleteById(Long id);

    Optional<Role> findByName(String name);
}