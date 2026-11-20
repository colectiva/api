package com.colectiva.api.controllers.geo.foundations.edges;

import com.colectiva.api.repositories.geo.foundations.nodes.PointRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EdgeControllerTest {
    @Test
    void acceptsIntegerAndDecimalDistancesAndRejectsMissingOrNonNumericValues() throws Exception {
        PointRepository repository = mock(PointRepository.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new EdgeController(repository)).build();
        mvc.perform(patch("/maps/edges/n/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"distance\":12}"))
                .andExpect(status().isNoContent());
        mvc.perform(patch("/maps/edges/w/2").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"distance\":12.5}"))
                .andExpect(status().isNoContent());
        for (String body : new String[]{"{}", "{\"distance\":\"bad\"}", "{\"distance\":null}"}) {
            mvc.perform(patch("/maps/edges/n/1").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verify(repository).updateNavigableDistance(1L, 12.0);
        verify(repository).updateWalkableDistance(2L, 12.5);
        verifyNoMoreInteractions(repository);
    }
}
