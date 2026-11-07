package com.colectiva.api.models.dto;

import com.colectiva.api.models.DockType;
import com.colectiva.api.models.OperationStatus;
import com.colectiva.api.models.projections.RouteNoBranchProjection;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record CombinedTripDto(
        LocalTime departureTime,
        LocalTime arrivalTime,
        long durationMinutes,
        int transfers,
        boolean connectionUncertain,
        List<Leg> legs) {

    public record Leg(
            Stop start,
            Stop end,
            RouteInfo route,
            BranchInfo branch,
            RouteStatus status,
            OperationInfo operation) {}

    public record Stop(Long id, DockInfo dock, LocalTime time) {}

    public record DockInfo(Long id, String name, DockType type, Double latitude, Double longitude) {}

    public record RouteInfo(Long id, String name, String description) {}

    public record BranchInfo(Long id, String name, LocalTime departureTime, String availability,
                             CompanyInfo company) {}

    public record CompanyInfo(Long id, String name) {}

    public record OperationInfo(long id, LocalDate operationDate, RouteNoBranchProjection forcedRoute,
                                OperationStatus forcedStatus, String manualMessage) {}
}
