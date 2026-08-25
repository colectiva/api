package com.colectiva.api.repositories;

import com.colectiva.api.models.Route;
import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.projections.ItineraryProjection;
import com.colectiva.api.models.projections.ScheduleProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalTime;
import java.util.List;

@RepositoryRestResource(
        collectionResourceRel = "schedules",
        path = "schedules",
        excerptProjection = ScheduleProjection.class
)
public interface ScheduleRepository extends JpaRepository<Schedule, Long> {


    @Override
    @PreAuthorize("hasAuthority('Schedule.Manage')")
    <S extends Schedule> S save(S entity);

    @Override
    @PreAuthorize("hasAuthority('Schedule.Manage')")
    void deleteById(Long id);

    // Expone el filtro en: /api/schedules/search/findByRouteId?routeId=1
    List<Schedule> findByRouteId(@Param("routeId") Long routeId);


    @Query("SELECT s FROM Schedule s JOIN s.route r WHERE s.dock.id = :originId AND s.time >= :time AND r.availability LIKE %:weekday%")
    List<Schedule> findStarts(@Param("originId") Long originId, @Param("time") LocalTime time, @Param("weekday") String weekday);

    @Query("SELECT s FROM Schedule s WHERE s.route.id IN :routeIds AND s.dock.id = :destId")
    List<Schedule> findEnds(@Param("routeIds") List<Long> routeIds, @Param("destId") Long destId);


}