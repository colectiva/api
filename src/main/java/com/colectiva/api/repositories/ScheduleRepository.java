package com.colectiva.api.repositories;

import com.colectiva.api.models.Route;
import com.colectiva.api.models.Schedule;
import com.colectiva.api.models.projections.ItineraryProjection;
import com.colectiva.api.models.projections.ScheduleProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RestResource;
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

    @Override
    @PreAuthorize("hasAuthority('Schedule.Manage')")
    void delete(Schedule entity);

    // Expone el filtro en: /api/schedules/search/findByRouteId?routeId=1
    List<Schedule> findByRouteId(@Param("routeId") Long routeId);

    List<Schedule> findByRouteIdOrderByIdAsc(Long routeId);


    @Query("SELECT s FROM Schedule s JOIN s.route r WHERE s.dock.id = :originId AND s.time >= :time AND r.branch.availability LIKE %:weekday%")
    List<Schedule> findStartsOld(@Param("originId") Long originId, @Param("time") LocalTime time, @Param("weekday") String weekday);

    @Query("SELECT s FROM Schedule s WHERE s.route.id IN :routeIds AND s.dock.id = :destId")
    List<Schedule> findEndsOld(@Param("routeIds") List<Long> routeIds, @Param("destId") Long destId);

    @Query("SELECT s FROM Schedule s JOIN FETCH s.route r JOIN FETCH s.dock d WHERE d.id = :originId AND s.time >= :time AND r.branch.availability LIKE %:weekday%")
    List<Schedule> findStarts(@Param("originId") Long originId, @Param("time") LocalTime time, @Param("weekday") String weekday);

    // Añadir JOIN FETCH a s.route y s.dock
    @Query("SELECT s FROM Schedule s JOIN FETCH s.route r JOIN FETCH s.dock d WHERE r.id IN :routeIds AND d.id = :destId")
    List<Schedule> findEnds(@Param("routeIds") List routeIds, @Param("destId") Long destId);

    @Query("""
            SELECT s FROM Schedule s
            JOIN FETCH s.route r
            JOIN FETCH r.branch b
            JOIN FETCH s.dock d
            WHERE s.time >= :time AND b.availability LIKE %:weekday%
            """)
    @RestResource(exported = false)
    List<Schedule> findForTripPlanning(@Param("time") LocalTime time, @Param("weekday") String weekday);

}