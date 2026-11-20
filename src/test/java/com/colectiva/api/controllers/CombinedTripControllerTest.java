package com.colectiva.api.controllers;

import com.colectiva.api.models.DockType;
import com.colectiva.api.models.OperationStatus;
import com.colectiva.api.models.dto.CombinedTripDto;
import com.colectiva.api.models.dto.RouteStatus;
import com.colectiva.api.services.CombinedTripService;
import com.colectiva.api.services.BranchService;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.repositories.ScheduleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CombinedTripControllerTest {
    @Test
    void httpValidatesLimitsUsingRealService() throws Exception {
        DockRepository docks = mock(DockRepository.class);
        when(docks.existsById(anyLong())).thenReturn(true);
        CombinedTripService service = new CombinedTripService(
                mock(ScheduleRepository.class), docks, mock(BranchService.class));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CombinedTripController(service)).build();
        for (String transfers : List.of("-1", "4", "not-a-number")) {
            mvc.perform(get("/api/combined-trips").param("origin", "1").param("destination", "2")
                            .param("date", "2026-11-06").param("time", "08:00")
                            .param("maxTransfers", transfers))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(get("/api/combined-trips").param("origin", "1").param("destination", "2")
                        .param("date", "2026-11-06").param("time", "08:00")
                        .param("maxTransfers", "3").param("minTransferMinutes", "180").param("limit", "100"))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void parsesParametersAndUsesDefaults() throws Exception {
        CombinedTripService service = mock(CombinedTripService.class);
        when(service.findTrips(1L, 2L, LocalTime.of(8, 0), LocalDate.of(2026, 11, 6), 10, 2, 20))
                .thenReturn(List.of());
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CombinedTripController(service)).build();

        mvc.perform(get("/api/combined-trips")
                        .param("origin", "1")
                        .param("destination", "2")
                        .param("date", "2026-11-06")
                        .param("time", "08:00"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
        verify(service).findTrips(1L, 2L, LocalTime.of(8, 0), LocalDate.of(2026, 11, 6), 10, 2, 20);
    }

    @Test
    void rejectsMalformedDateAndTime() throws Exception {
        CombinedTripService service = mock(CombinedTripService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CombinedTripController(service)).build();
        mvc.perform(get("/api/combined-trips")
                        .param("origin", "1")
                        .param("destination", "2")
                        .param("date", "not-a-date")
                        .param("time", "08:00"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/combined-trips")
                        .param("origin", "1")
                        .param("destination", "2")
                        .param("date", "2026-11-06")
                        .param("time", "25:00"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void serializesTripAndPassesExplicitLimits() throws Exception {
        CombinedTripService service = mock(CombinedTripService.class);
        LocalTime time = LocalTime.of(8, 0);
        LocalDate date = LocalDate.of(2026, 11, 6);
        CombinedTripDto.DockInfo dock = new CombinedTripDto.DockInfo(1L, "A", DockType.PUBLIC, 1.0, 2.0);
        CombinedTripDto.Stop stop = new CombinedTripDto.Stop(10L, dock, time);
        CombinedTripDto.RouteInfo route = new CombinedTripDto.RouteInfo(3L, "Route", "Description");
        CombinedTripDto.BranchInfo branch = new CombinedTripDto.BranchInfo(4L, "Branch", time, "V", null);
        CombinedTripDto.OperationInfo operation = new CombinedTripDto.OperationInfo(
                5L, date, null, OperationStatus.DELAYED, "Delay");
        CombinedTripDto.Leg leg = new CombinedTripDto.Leg(stop, stop, route, branch, RouteStatus.OK, operation);
        CombinedTripDto trip = new CombinedTripDto(time, time, 0, 0, false, List.of(leg));
        when(service.findTrips(1L, 2L, time, date, 5, 1, 3)).thenReturn(List.of(trip));
        when(service.filterRedundantTrips(List.of(trip))).thenReturn(List.of(trip));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new CombinedTripController(service)).build();

        mvc.perform(get("/api/combined-trips")
                        .param("origin", "1").param("destination", "2")
                        .param("date", "2026-11-06").param("time", "08:00")
                        .param("minTransferMinutes", "5").param("maxTransfers", "1").param("limit", "3"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [{"transfers":0,"connectionUncertain":false,"legs":[{
                          "start":{"id":10,"dock":{"id":1,"type":"PUBLIC"}},
                          "route":{"id":3},"branch":{"id":4},"status":"OK",
                          "operation":{"forcedStatus":"DELAYED","manualMessage":"Delay"}
                        }]}]
                        """));
        verify(service).findTrips(1L, 2L, time, date, 5, 1, 3);
    }
}
