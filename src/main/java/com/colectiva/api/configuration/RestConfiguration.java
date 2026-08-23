package com.colectiva.api.configuration;
import jakarta.persistence.EntityManager;
import jakarta.persistence.metamodel.Type;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.rest.core.config.RepositoryRestConfiguration;
import org.springframework.data.rest.webmvc.config.RepositoryRestConfigurer;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

@Configuration
public class RestConfiguration implements RepositoryRestConfigurer {

    private final EntityManager entityManager;

    public RestConfiguration(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void configureRepositoryRestConfiguration(RepositoryRestConfiguration config, CorsRegistry cors) {
        // Obtenemos dinámicamente todas las clases marcadas con @Entity
        Class<?>[] classes = entityManager.getMetamodel()
                .getEntities().stream()
                .map(Type::getJavaType)
                .toArray(Class[]::new);

        /*cors.addMapping("/api/**")
                .allowedOrigins("*") // Cambialo por el puerto de tu frontend
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE")
                .allowedHeaders("*")
                .allowCredentials(true); //*/

        // Le decimos a Spring Data REST que exponga sus IDs
        config.exposeIdsFor(classes);
    }
}