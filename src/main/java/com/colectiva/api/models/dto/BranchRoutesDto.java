package com.colectiva.api.models.dto;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.RouteCondition;
import com.colectiva.api.models.tide.NetworkStation;

import java.time.LocalTime;
import java.util.List;

public record BranchRoutesDto(Long id, String name, String availability, LocalTime departureTime,
                              List<RouteDto> routes) {
    public static BranchRoutesDto from(Branch branch) {
        return new BranchRoutesDto(branch.getId(), branch.getName(), branch.getAvailability(),
                branch.getDepartureTime(), branch.getRoutes().stream().map(RouteDto::from).toList());
    }

    public record RouteDto(Long id, String name, String description, Boolean original,
                           List<ConditionDto> conditions) {
        private static RouteDto from(Route route) {
            return new RouteDto(route.getId(), route.getName(), route.getDescription(), route.getOriginal(),
                    route.getConditions().stream().map(ConditionDto::from).toList());
        }
    }

    public record ConditionDto(Long id, StationDto station, Double minLevel, Double maxLevel) {
        private static ConditionDto from(RouteCondition condition) {
            NetworkStation station = condition.getStation();
            return new ConditionDto(condition.getId(), station == null ? null : new StationDto(station.getId(), station.getName()),
                    condition.getMinLevel(), condition.getMaxLevel());
        }
    }

    public record StationDto(Long id, String name) {}
}
