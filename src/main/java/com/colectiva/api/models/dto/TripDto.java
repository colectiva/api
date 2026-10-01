package com.colectiva.api.models.dto;

import com.colectiva.api.models.projections.BranchProjection;
import com.colectiva.api.models.projections.DailyOperationBasicProjection;
import com.colectiva.api.models.projections.RouteNoBranchProjection;
import com.colectiva.api.models.projections.ScheduleBasicProjection;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TripDto {
    private ScheduleBasicProjection start;
    private ScheduleBasicProjection end;
    private RouteNoBranchProjection route;
    private RouteStatus status;
    private DailyOperationBasicProjection operation;
    private OriginalSchedule originalSchedule;
    private BranchProjection branch;

    @Data
    @AllArgsConstructor
    public static class OriginalSchedule {
        private ScheduleBasicProjection start;
        private ScheduleBasicProjection end;
    }
}