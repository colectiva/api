package com.colectiva.api.controllers;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Company;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.RouteCondition;
import com.colectiva.api.models.dto.BranchRequestFromDockDto;
import com.colectiva.api.models.tide.NetworkStation;
import com.colectiva.api.repositories.BranchRepository;
import com.colectiva.api.repositories.CompanyRepository;
import com.colectiva.api.repositories.DockRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BranchControllerTest {
    private final BranchRepository branches = mock(BranchRepository.class);
    private final DockRepository docks = mock(DockRepository.class);
    private final CompanyRepository companies = mock(CompanyRepository.class);
    private final BranchController controller = new BranchController(branches, docks, companies);

    @Test
    void postWithExistingIdUpdatesInsteadOfCreatingAnotherBranch() {
        Branch branch = new Branch();
        branch.setId(5L);
        Dock dock = new Dock();
        Company company = new Company();
        BranchRequestFromDockDto request = new BranchRequestFromDockDto(
                "Updated branch", "L-M-X", 2L, 3L, LocalTime.of(9, 0), 5L);
        when(branches.findById(5L)).thenReturn(Optional.of(branch));
        when(docks.findById(3L)).thenReturn(Optional.of(dock));
        when(companies.findById(2L)).thenReturn(Optional.of(company));
        when(branches.save(branch)).thenReturn(branch);

        var response = controller.createFromDock(request);

        assertSame(branch, response.getBody());
        verify(branches, times(1)).save(branch);
    }

    @Test
    void pageContainsDetachedRouteAndStationData() {
        NetworkStation station = new NetworkStation();
        station.setId(11L);
        station.setName("Hidrómetro");
        RouteCondition condition = new RouteCondition();
        condition.setId(21L);
        condition.setStation(station);
        condition.setMinLevel(1.5);
        condition.setMaxLevel(3.0);
        Route route = new Route();
        route.setId(31L);
        route.setName("Ruta principal");
        route.setDescription("Descripción");
        route.setOriginal(true);
        route.setConditions(new ArrayList<>(List.of(condition)));
        Branch branch = new Branch();
        branch.setId(41L);
        branch.setName("Ramal norte");
        branch.setAvailability("L-M");
        branch.setDepartureTime(LocalTime.of(10, 0));
        branch.setRoutes(new ArrayList<>(List.of(route)));
        when(branches.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(branch), PageRequest.of(0, 1), 2));

        var result = controller.getPaginatedBranches(PageRequest.of(0, 1)).getBody();
        branch.getRoutes().clear();
        route.getConditions().clear();
        station.setName("Modificado");

        assertEquals(2, result.getTotalElements());
        var resultBranch = result.getContent().getFirst();
        assertEquals("Ramal norte", resultBranch.name());
        assertEquals("Ruta principal", resultBranch.routes().getFirst().name());
        assertEquals("Hidrómetro", resultBranch.routes().getFirst().conditions().getFirst().station().name());
    }

    @Test
    void pageSerializesEmptyAndNestedCollectionsWithExistingShape() throws Exception {
        NetworkStation station = new NetworkStation();
        station.setId(11L);
        station.setName("Hidrómetro");
        RouteCondition condition = new RouteCondition();
        condition.setId(21L);
        condition.setStation(station);
        condition.setMinLevel(1.5);
        condition.setMaxLevel(3.0);
        Route route = new Route();
        route.setId(31L);
        route.setName("Ruta");
        route.setDescription("Descripción");
        route.setOriginal(true);
        route.setConditions(List.of(condition));
        Branch branch = new Branch();
        branch.setId(41L);
        branch.setName("Ramal");
        branch.setAvailability("L");
        branch.setDepartureTime(LocalTime.of(10, 0));
        branch.setRoutes(List.of(route));
        Branch empty = new Branch();
        empty.setId(42L);
        empty.setRoutes(List.of());
        when(branches.findAll(any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(List.of(branch, empty), invocation.getArgument(0), 2));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(new org.springframework.data.web.PageableHandlerMethodArgumentResolver())
                .build();

        mvc.perform(get("/branches/page").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(41))
                .andExpect(jsonPath("$.content[0].routes[0].id").value(31))
                .andExpect(jsonPath("$.content[0].routes[0].conditions[0].station.id").value(11))
                .andExpect(jsonPath("$.content[0].routes[0].conditions[0].station.name").value("Hidrómetro"))
                .andExpect(jsonPath("$.content[0].routes[0].conditions[0].minLevel").value(1.5))
                .andExpect(jsonPath("$.content[1].routes").isEmpty());
    }

    @Test
    void departuresRejectsInvalidDayAndNormalizesValidOne() throws Exception {
        com.colectiva.api.services.BranchService service = mock(com.colectiva.api.services.BranchService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(controller, "branchService", service);
        when(service.getBranchesWithExpectedRoute(any(), any())).thenReturn(List.of());
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();

        for (String day : List.of("", "LM", "A", "%", "L%")) {
            mvc.perform(get("/branches/departures").param("day", day).param("targetDate", "2026-11-06"))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(service);

        mvc.perform(get("/branches/departures").param("day", "v").param("targetDate", "2026-11-06"))
                .andExpect(status().isOk());
        verify(service).getBranchesWithExpectedRoute("V", java.time.LocalDate.of(2026, 11, 6));
    }
}
