package com.colectiva.api.repositories.tide;

import com.colectiva.api.models.tide.NetworkStation;
import com.colectiva.api.models.tide.Tide;
import com.colectiva.api.models.tide.projections.TideSimpleProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.rest.core.annotation.RestResource;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@RepositoryRestResource(path="tides")
public interface TideRepository extends JpaRepository<Tide, String> {

    @RestResource(path = "atTime")
    Optional<Tide> findFirstByStationIdAndStartBetweenOrderByStartDescForecastAsc(
            @Param("stationId") Long stationId,
            @Param("start") Timestamp start, // dateTime - 3 horas
            @Param("end") Timestamp end      // dateTime
    );

    @RestResource(path = "lastData")
    TideSimpleProjection findFirstByStationIdAndForecastFalseOrderByStartDesc(@Param("stationId") Long stationId);

    @RestResource(path = "topData")
    List<Tide> findTop14ByStationIdAndForecastFalseOrderByStartDesc(@Param("stationId") Long stationId);

    // GET /tides/search/todayForecast?stationId=52&start=2026-09-19T00:00:00.000&end=2026-09-20T23:59:59.000
    @RestResource(path = "todayForecast")
    List<Tide> findByStationIdAndForecastTrueAndStartBetween(
            @Param("stationId") Long stationId,
            @Param("start") Timestamp start,
            @Param("end") Timestamp end
    );

    @Override
    @RestResource(exported = false)
    <S extends Tide> S save(S entity);

    @Override
    @RestResource(exported = false)
    <S extends Tide> List<S> saveAll(Iterable<S> entities);

    @Override
    @RestResource(exported = false)
    void deleteById(String id);

    @Override
    @RestResource(exported = false)
    void delete(Tide entity);

    @Transactional
    @RestResource(exported = false)
    void deleteByStationIdAndForecastTrueAndStartBetween(Long stationId, Timestamp start, Timestamp end);

    @Override
    @RestResource(exported = false)
    void deleteAll();

}