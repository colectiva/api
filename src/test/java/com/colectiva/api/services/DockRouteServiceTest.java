package com.colectiva.api.services;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.dto.DockRouteResponse;
import com.colectiva.api.repositories.DockRepository;
import com.colectiva.api.repositories.geo.foundations.nodes.PointRepository;
import com.colectiva.api.repositories.geo.foundations.nodes.ServiceableSegmentProjection;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DockRouteServiceTest {

    @Test
    void routeStartsAtLastOriginOccurrenceBeforeDestination() {
        DockRepository dockRepository = mock(DockRepository.class);
        PointRepository pointRepository = mock(PointRepository.class);
        when(dockRepository.findById(1L)).thenReturn(Optional.of(dock(1L, 0.1, 0.1)));
        when(dockRepository.findById(2L)).thenReturn(Optional.of(dock(2L, 4.1, 4.1)));
        List<ServiceableSegmentProjection> segments = List.of(
                segment(1L, 0, 0, 2L, 1, 1, 1),
                segment(2L, 1, 1, 3L, 2, 2, 2),
                segment(3L, 2, 2, 6L, 0, 0, 3),
                segment(6L, 0, 0, 4L, 3, 3, 4),
                segment(4L, 3, 3, 5L, 4, 4, 5)
        );
        when(pointRepository.findServiceableSegmentsByRoute("12")).thenReturn(segments);

        DockRouteResponse response = new DockRouteService(dockRepository, pointRepository)
                .findRoute("12", 1L, 2L);

        assertEquals(5, response.coordinates().size());
        assertCoordinate(response.coordinates().get(0), 0, 0.1, 0.1);
        assertCoordinate(response.coordinates().get(1), 1, 0, 0);
        assertCoordinate(response.coordinates().get(2), 2, 3, 3);
        assertCoordinate(response.coordinates().get(3), 3, 4, 4);
        assertCoordinate(response.coordinates().get(4), 4, 4.1, 4.1);
    }

    private Dock dock(Long id, double latitude, double longitude) {
        Dock dock = new Dock();
        dock.setId(id);
        dock.setLatitude(latitude);
        dock.setLongitude(longitude);
        return dock;
    }

    private ServiceableSegmentProjection segment(
            Long originId, double originLatitude, double originLongitude,
            Long targetId, double targetLatitude, double targetLongitude, int sequence) {
        return new ServiceableSegmentProjection(originId, originLatitude, originLongitude,
                targetId, targetLatitude, targetLongitude, sequence);
    }

    private void assertCoordinate(
            DockRouteResponse.Coordinate coordinate, int sequence, double latitude, double longitude) {
        assertEquals(sequence, coordinate.sequence());
        assertEquals(latitude, coordinate.latitude());
        assertEquals(longitude, coordinate.longitude());
    }
}
