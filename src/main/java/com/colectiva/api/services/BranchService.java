package com.colectiva.api.services;

import com.colectiva.api.models.Branch;
import com.colectiva.api.models.DailyOperation;
import com.colectiva.api.models.Route;
import com.colectiva.api.models.RouteCondition;
import com.colectiva.api.models.dto.BranchExpectedRouteDto;
import com.colectiva.api.models.projections.BranchFullProjection;
import com.colectiva.api.models.projections.DailyOperationBasicProjection;
import com.colectiva.api.models.projections.RouteNoBranchProjection;
import com.colectiva.api.models.tide.Tide;
import com.colectiva.api.repositories.BranchRepository;
import com.colectiva.api.repositories.DailyOperationRepository;
import com.colectiva.api.repositories.tide.TideRepository;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.projection.ProjectionFactory;
import org.springframework.data.projection.SpelAwareProxyProjectionFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import com.colectiva.api.models.dto.RouteStatus;

@Service
public class BranchService {

    @Autowired
    private BranchRepository branchRepository;
    @Autowired
    private DailyOperationRepository dailyOperationRepository;
    @Autowired
    private TideRepository tideRepository;

    private final ProjectionFactory projectionFactory = new SpelAwareProxyProjectionFactory();

    // Clase auxiliar interna para mantener el estado y la desviación de cada ruta evaluada
    private static class RouteEvaluation {
        Route route;
        RouteStatus status;
        double deviation;

        RouteEvaluation(Route route, RouteStatus status, double deviation) {
            this.route = route;
            this.status = status;
            this.deviation = deviation;
        }
    }

    @Transactional(readOnly = true)
    public List<BranchExpectedRouteDto> getBranchesWithExpectedRoute(String day, LocalDate targetDate) {
        List<Branch> branches = branchRepository.findByDay(day);
        List<BranchExpectedRouteDto> result = new ArrayList<>();

        System.out.println("DAY: " + day);
        System.out.println("BRANCHES ENCONTRADOS: " + branches.size());
        for (Branch branch : branches) {

            var e = evaluateExpectedRoute(branch, targetDate);

            result.add(e);
        }

        return result;
    }

    public BranchExpectedRouteDto evaluateExpectedRoute(Branch branch, LocalDate targetDate) {
        BranchFullProjection branchProjection = projectionFactory.createProjection(BranchFullProjection.class, branch);

        Optional<DailyOperation> dailyOp = dailyOperationRepository.findByBranchIdAndOperationDate(branch.getId(), targetDate);
        DailyOperationBasicProjection operationProjection = dailyOp
                .map(op -> projectionFactory.createProjection(DailyOperationBasicProjection.class, op))
                .orElse(null);

        List<Route> routes = branch.getRoutes();
        if (routes == null || routes.isEmpty()) {
            return new BranchExpectedRouteDto(branchProjection, null, operationProjection,RouteStatus.UNKNOWN);
        }

        Route originalRoute = routes.stream()
                .filter(r -> Boolean.TRUE.equals(r.getOriginal()))
                .findFirst()
                .orElse(routes.getFirst()); // Seguridad por si ninguna está marcada como original

        LocalDateTime departureTime = LocalDateTime.of(targetDate, branch.getDepartureTime());
        Timestamp departureTimestamp = Timestamp.valueOf(departureTime);

        // 2. Evaluar todas las rutas
        List<RouteEvaluation> evaluations = new ArrayList<>();
        for (Route route : routes) {
            evaluations.add(evaluateRoute(route, departureTimestamp));
        }

        // 3. Buscar si hay alguna ruta OK
        List<RouteEvaluation> okRoutes = evaluations.stream()
                .filter(e -> e.status == RouteStatus.OK)
                .toList();

        if (!okRoutes.isEmpty()) {
            // Si hay varias OK, priorizamos la original si está entre ellas
            RouteEvaluation bestOk = okRoutes.stream()
                    .filter(e -> Boolean.TRUE.equals(e.route.getOriginal()))
                    .findFirst()
                    .orElse(okRoutes.getFirst());
            var routeProjection = projectionFactory.createProjection(RouteNoBranchProjection.class, bestOk.route);
            return new BranchExpectedRouteDto(branchProjection, routeProjection, operationProjection, RouteStatus.OK);
        }

        // 4. No hay rutas OK. Filtramos las UNKNOWN para buscar la que más se acerque
        List<RouteEvaluation> knownEvaluations = evaluations.stream()
                .filter(e -> e.status != RouteStatus.UNKNOWN)
                .toList();

        if (!knownEvaluations.isEmpty()) {
            // Buscar la de menor desviación
            RouteEvaluation closest = knownEvaluations.getFirst();
            for (RouteEvaluation eval : knownEvaluations) {
                // Si la desviación es menor, o si es igual pero la evaluada es la original, gana
                if (eval.deviation < closest.deviation ||
                        (eval.deviation == closest.deviation && Boolean.TRUE.equals(eval.route.getOriginal()))) {
                    closest = eval;
                }
            }
            return new BranchExpectedRouteDto(branchProjection, projectionFactory.createProjection(RouteNoBranchProjection.class, closest.route), operationProjection, closest.status);
        }

        // 5. Si todas fallaron por falta de datos, prevalece la original como UNKNOWN
        return new BranchExpectedRouteDto(branchProjection, projectionFactory.createProjection(RouteNoBranchProjection.class, originalRoute), operationProjection, RouteStatus.UNKNOWN);
    }

    private RouteEvaluation evaluateRoute(Route route, Timestamp departureTimestamp) {
        List<RouteCondition> conditions = route.getConditions();

        // Si no tiene condiciones, la consideramos OK por defecto
        if (conditions == null || conditions.isEmpty()) {
            return new RouteEvaluation(route, RouteStatus.OK, 0.0);
        }

        double maxDeviationForRoute = 0.0;
        RouteStatus finalRouteStatus = RouteStatus.OK;

        Timestamp minusThreeHours = Timestamp.valueOf(
                departureTimestamp.toLocalDateTime().minusHours(3)
        );

        for (RouteCondition condition : conditions) {
            Optional<Tide> tideData = tideRepository.findFirstByStationIdAndStartBetweenOrderByStartDescForecastAsc(
                    condition.getStation().getId(), minusThreeHours, departureTimestamp);
            Hibernate.initialize(condition.getStation());
            // Si falta el dato de marea para cualquier condición, toda la ruta es UNKNOWN
            if (tideData.isEmpty()) {
                return new RouteEvaluation(route, RouteStatus.UNKNOWN, 0.0);
            }

            Double tideValue = tideData.get().getValue();
            Double minLevel = condition.getMinLevel();
            Double maxLevel = condition.getMaxLevel();

            double currentDeviation = 0.0;
            RouteStatus currentStatus = RouteStatus.OK;

            // Calcular desviación para esta condición particular
            if (minLevel != null && tideValue < minLevel) {
                currentDeviation = minLevel - tideValue;
                currentStatus = RouteStatus.LOW_TIDE;
            } else if (maxLevel != null && tideValue > maxLevel) {
                currentDeviation = tideValue - maxLevel;
                currentStatus = RouteStatus.HIGH_TIDE;
            }

            // Si una ruta tiene varias condiciones, nos quedamos con el "peor" caso (mayor desviación)
            // que es el que dictamina por qué la ruta no es viable.
            if (currentDeviation > maxDeviationForRoute) {
                maxDeviationForRoute = currentDeviation;
                finalRouteStatus = currentStatus;
            }
        }

        return new RouteEvaluation(route, finalRouteStatus, maxDeviationForRoute);
    }
}