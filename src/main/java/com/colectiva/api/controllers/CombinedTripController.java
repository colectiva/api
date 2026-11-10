package com.colectiva.api.controllers;

import com.colectiva.api.models.dto.CombinedTripDto;
import com.colectiva.api.services.CombinedTripService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/combined-trips")
@RequiredArgsConstructor
public class CombinedTripController {

    private final CombinedTripService combinedTripService;

    @GetMapping
    public List<CombinedTripDto> findTrips(
            @RequestParam Long origin,
            @RequestParam Long destination,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "10") int minTransferMinutes,
            @RequestParam(defaultValue = "2") int maxTransfers,
            @RequestParam(defaultValue = "20") int limit) {
        return combinedTripService.filterRedundantTrips(combinedTripService.findTrips(
                origin, destination, time, date, minTransferMinutes, maxTransfers, limit));
    }
}
