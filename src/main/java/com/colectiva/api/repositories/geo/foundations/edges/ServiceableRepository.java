package com.colectiva.api.repositories.geo.foundations.edges;

import com.colectiva.api.models.geo.foundations.edges.Serviceable;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

@RepositoryRestResource(exported = false)
public interface ServiceableRepository extends Neo4jRepository<Serviceable, Long> {
    
}
