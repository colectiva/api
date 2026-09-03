package com.colectiva.api.configuration;
import jakarta.persistence.EntityManager;
import jakarta.persistence.metamodel.Type;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.neo4j.core.mapping.Neo4jMappingContext;
import org.springframework.data.rest.core.config.RepositoryRestConfiguration;
import org.springframework.data.rest.webmvc.config.RepositoryRestConfigurer;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

@Configuration
public class RestConfiguration implements RepositoryRestConfigurer {

    private final EntityManager entityManager;
    private final Neo4jMappingContext neo4jMappingContext;

    public RestConfiguration(EntityManager entityManager, Neo4jMappingContext neo4jMappingContext) {
        this.entityManager = entityManager;
        this.neo4jMappingContext = neo4jMappingContext;
    }

    @Override
    public void configureRepositoryRestConfiguration(RepositoryRestConfiguration config, CorsRegistry cors) {
        // Obtenemos dinámicamente todas las clases marcadas con @Entity
        Class<?>[] classes = entityManager.getMetamodel()
                .getEntities().stream()
                .map(Type::getJavaType)
                .toArray(Class[]::new);

        Class<?>[] neo4jClasses = neo4jMappingContext.getPersistentEntities().stream()
                .map(entity -> entity.getType())
                .toArray(Class[]::new);

        config.exposeIdsFor(classes);
        config.exposeIdsFor(neo4jClasses);
    }
}