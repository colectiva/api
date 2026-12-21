package com.colectiva.api.configuration;

import com.colectiva.api.models.RouteCondition;
import com.colectiva.api.models.geo.basic.Country;
import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.colectiva.api.models.geo.maps.Via;
import com.colectiva.api.models.tide.StationsToSync;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.rest.core.event.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryWriteGuardTest {
    private final AnnotatedEventHandlerInvoker invoker = new AnnotatedEventHandlerInvoker();

    RepositoryWriteGuardTest() {
        invoker.postProcessAfterInitialization(new RepositoryWriteGuard(), "repositoryWriteGuard");
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void everyWriteEventRequiresTheEntityPermission() {
        Map<Object, String> required = Map.of(
                new RouteCondition(), "Route.Manage",
                new Point(), "Map.Editor",
                new Via(), "Map.Editor",
                new Country(), "Country.Manage",
                new StationsToSync(), "Tide.Manage");
        required.forEach((entity, authority) -> {
            List<RepositoryEvent> events = List.of(
                    new BeforeCreateEvent(entity), new BeforeSaveEvent(entity), new BeforeDeleteEvent(entity),
                    new BeforeLinkSaveEvent(entity, new Object()), new BeforeLinkDeleteEvent(entity, new Object()));
            for (RepositoryEvent event : events) {
                SecurityContextHolder.clearContext();
                assertThrows(AuthenticationCredentialsNotFoundException.class, () -> invoker.onApplicationEvent(event));
                SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                        "key", "anonymous", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
                assertThrows(AuthenticationCredentialsNotFoundException.class, () -> invoker.onApplicationEvent(event));
                SecurityContextHolder.getContext().setAuthentication(authenticated("Other.Permission"));
                assertThrows(AccessDeniedException.class, () -> invoker.onApplicationEvent(event),
                        event.getClass().getSimpleName() + " " + entity.getClass().getSimpleName());
                SecurityContextHolder.getContext().setAuthentication(authenticated(authority));
                assertDoesNotThrow(() -> invoker.onApplicationEvent(event));
            }
        });
    }

    @Test
    void readsAndUnrelatedEntitiesAreNotAffected() {
        SecurityContextHolder.clearContext();
        assertDoesNotThrow(() -> invoker.onApplicationEvent(new AfterSaveEvent(new RouteCondition())));
        assertDoesNotThrow(() -> invoker.onApplicationEvent(new BeforeCreateEvent("not guarded")));
    }

    private static UsernamePasswordAuthenticationToken authenticated(String authority) {
        return new UsernamePasswordAuthenticationToken("user", null, List.of(new SimpleGrantedAuthority(authority)));
    }
}
