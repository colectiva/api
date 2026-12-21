package com.colectiva.api.configuration;

import com.colectiva.api.models.RouteCondition;
import com.colectiva.api.models.geo.basic.Country;
import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.colectiva.api.models.geo.maps.Via;
import com.colectiva.api.models.tide.StationsToSync;
import org.springframework.data.rest.core.annotation.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Protege las escrituras que entran por Spring Data REST en repositorios exportados
 * sin {@code @PreAuthorize}. Solo se dispara con peticiones HTTP de Spring Data REST,
 * así que los usos internos de esos repositorios (servicios, sincronizaciones) no cambian.
 */
@Component
@RepositoryEventHandler
public class RepositoryWriteGuard {
    static final String ROUTE_MANAGE = "Route.Manage";
    static final String MAP_EDITOR = "Map.Editor";
    static final String COUNTRY_MANAGE = "Country.Manage";
    static final String TIDE_MANAGE = "Tide.Manage";

    // RouteCondition → Route.Manage
    @HandleBeforeCreate public void beforeCreate(RouteCondition e) { require(ROUTE_MANAGE); }
    @HandleBeforeSave public void beforeSave(RouteCondition e) { require(ROUTE_MANAGE); }
    @HandleBeforeDelete public void beforeDelete(RouteCondition e) { require(ROUTE_MANAGE); }
    @HandleBeforeLinkSave public void beforeLinkSave(RouteCondition e, Object linked) { require(ROUTE_MANAGE); }
    @HandleBeforeLinkDelete public void beforeLinkDelete(RouteCondition e, Object linked) { require(ROUTE_MANAGE); }

    // Point (Neo4j) → Map.Editor
    @HandleBeforeCreate public void beforeCreate(Point e) { require(MAP_EDITOR); }
    @HandleBeforeSave public void beforeSave(Point e) { require(MAP_EDITOR); }
    @HandleBeforeDelete public void beforeDelete(Point e) { require(MAP_EDITOR); }
    @HandleBeforeLinkSave public void beforeLinkSave(Point e, Object linked) { require(MAP_EDITOR); }
    @HandleBeforeLinkDelete public void beforeLinkDelete(Point e, Object linked) { require(MAP_EDITOR); }

    // Via → Map.Editor
    @HandleBeforeCreate public void beforeCreate(Via e) { require(MAP_EDITOR); }
    @HandleBeforeSave public void beforeSave(Via e) { require(MAP_EDITOR); }
    @HandleBeforeDelete public void beforeDelete(Via e) { require(MAP_EDITOR); }
    @HandleBeforeLinkSave public void beforeLinkSave(Via e, Object linked) { require(MAP_EDITOR); }
    @HandleBeforeLinkDelete public void beforeLinkDelete(Via e, Object linked) { require(MAP_EDITOR); }

    // Country → Country.Manage
    @HandleBeforeCreate public void beforeCreate(Country e) { require(COUNTRY_MANAGE); }
    @HandleBeforeSave public void beforeSave(Country e) { require(COUNTRY_MANAGE); }
    @HandleBeforeDelete public void beforeDelete(Country e) { require(COUNTRY_MANAGE); }
    @HandleBeforeLinkSave public void beforeLinkSave(Country e, Object linked) { require(COUNTRY_MANAGE); }
    @HandleBeforeLinkDelete public void beforeLinkDelete(Country e, Object linked) { require(COUNTRY_MANAGE); }

    // StationsToSync → Tide.Manage
    @HandleBeforeCreate public void beforeCreate(StationsToSync e) { require(TIDE_MANAGE); }
    @HandleBeforeSave public void beforeSave(StationsToSync e) { require(TIDE_MANAGE); }
    @HandleBeforeDelete public void beforeDelete(StationsToSync e) { require(TIDE_MANAGE); }
    @HandleBeforeLinkSave public void beforeLinkSave(StationsToSync e, Object linked) { require(TIDE_MANAGE); }
    @HandleBeforeLinkDelete public void beforeLinkDelete(StationsToSync e, Object linked) { require(TIDE_MANAGE); }

    static void require(String authority) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException("Se requiere autenticación");
        }
        boolean allowed = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority::equals);
        if (!allowed) {
            throw new AccessDeniedException("Falta el permiso " + authority);
        }
    }
}
