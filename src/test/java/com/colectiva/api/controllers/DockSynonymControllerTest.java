package com.colectiva.api.controllers;

import com.colectiva.api.models.dto.DockSynonymDto;
import com.colectiva.api.services.DockSynonymService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DockSynonymControllerTest {
    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void endpointsReturnExpectedResponses() throws Exception {
        DockSynonymService service = mock(DockSynonymService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new StandaloneController(service)).build();
        var synonym = new DockSynonymDto(2L, "salita");
        when(service.list(1L)).thenReturn(List.of(synonym));
        when(service.add(1L, "salita")).thenReturn(synonym);
        mvc.perform(get("/docks/1/synonyms"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].synonym").value("salita"));
        mvc.perform(post("/docks/1/synonyms").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"synonym\":\"salita\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(2));
        mvc.perform(delete("/docks/1/synonyms/2")).andExpect(status().isNoContent());
        verify(service).delete(1L, 2L);
    }

    @Test
    void mutationsRequireDockManage() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(Config.class)) {
            DockSynonymController controller = context.getBean(DockSynonymController.class);
            DockSynonymService service = context.getBean(DockSynonymService.class);
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken("user", null,
                            List.of(new SimpleGrantedAuthority("Dock.Delete"))));
            assertThrows(AccessDeniedException.class,
                    () -> controller.add(1L, new DockSynonymController.SynonymRequest("salita")));
            assertThrows(AccessDeniedException.class, () -> controller.delete(1L, 2L));
            verifyNoInteractions(service);
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken("editor", null,
                            List.of(new SimpleGrantedAuthority("Dock.Manage"))));
            controller.add(1L, new DockSynonymController.SynonymRequest("salita"));
            controller.delete(1L, 2L);
            verify(service).add(1L, "salita");
            verify(service).delete(1L, 2L);
        }
    }

    @Configuration
    @EnableMethodSecurity
    static class Config {
        @Bean DockSynonymService service() { return mock(DockSynonymService.class); }
        @Bean DockSynonymController controller(DockSynonymService service) {
            return new DockSynonymController(service);
        }
    }

    @RestController
    static class StandaloneController extends DockSynonymController {
        StandaloneController(DockSynonymService service) {
            super(service);
        }
    }
}
