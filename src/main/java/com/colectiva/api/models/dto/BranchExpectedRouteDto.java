package com.colectiva.api.models.dto;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.projections.BranchFullProjection;
import com.colectiva.api.models.projections.DailyOperationBasicProjection;
import com.colectiva.api.models.projections.DailyOperationProjection;
import com.colectiva.api.models.projections.RouteNoBranchProjection;
import lombok.AllArgsConstructor;
import lombok.Data;


@Data
@AllArgsConstructor
public class BranchExpectedRouteDto {
    private BranchFullProjection branch;
    private RouteNoBranchProjection expectedRoute;
    private DailyOperationBasicProjection operation;
    private RouteStatus status;
}