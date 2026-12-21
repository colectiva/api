package com.colectiva.api.services;

import com.colectiva.api.models.OperationStatus;
import com.colectiva.api.models.dto.BranchExpectedRouteDto;
import com.colectiva.api.models.dto.RouteStatus;
import com.colectiva.api.models.projections.DailyOperationBasicProjection;
import com.colectiva.api.models.projections.RouteNoBranchProjection;

import java.time.LocalDate;

/** Reglas compartidas por los buscadores de viajes (/api/next-trips y /api/combined-trips). */
public final class TripRouteSelection {
    private TripRouteSelection() {}

    /** Letra de disponibilidad del día: L M X J V S D. */
    public static String weekdayCode(LocalDate date) {
        return switch (date.getDayOfWeek()) {
            case MONDAY -> "L";
            case TUESDAY -> "M";
            case WEDNESDAY -> "X";
            case THURSDAY -> "J";
            case FRIDAY -> "V";
            case SATURDAY -> "S";
            case SUNDAY -> "D";
        };
    }

    /**
     * ID del recorrido que corre ese día, o null si el ramal no sale:
     * se excluyen las operaciones canceladas y un recorrido forzado reemplaza al esperado.
     */
    public static Long selectedRouteId(BranchExpectedRouteDto evaluation) {
        DailyOperationBasicProjection operation = evaluation.getOperation();
        if (operation != null && operation.getForcedStatus() == OperationStatus.CANCELLED) {
            return null;
        }
        RouteNoBranchProjection selected = operation != null && operation.getForcedRoute() != null
                ? operation.getForcedRoute() : evaluation.getExpectedRoute();
        return selected == null ? null : selected.getId();
    }

    public static boolean isSelectedRoute(Long routeId, BranchExpectedRouteDto evaluation) {
        Long selected = selectedRouteId(evaluation);
        return selected != null && selected.equals(routeId);
    }

    /** Estado de marea del recorrido: el evaluado si es el esperado, UNKNOWN si es otro (forzado). */
    public static RouteStatus statusFor(Long routeId, BranchExpectedRouteDto evaluation) {
        return evaluation.getExpectedRoute() != null && evaluation.getExpectedRoute().getId().equals(routeId)
                ? evaluation.getStatus() : RouteStatus.UNKNOWN;
    }
}
