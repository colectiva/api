package com.colectiva.api.models.projections;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.DailyOperation;
import com.colectiva.api.models.Dock;
import com.colectiva.api.models.OperationStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.rest.core.config.Projection;

import java.time.LocalDate;
import java.time.LocalTime;

@Projection(name = "populated", types = { DailyOperation.class })
public interface DailyOperationProjection {
    long getId();
    LocalDate getOperationDate();
    BranchProjection getBranch();
    RouteNoBranchProjection getForcedRoute();
    OperationStatus getForcedStatus();
    String getManualMessage();
}

