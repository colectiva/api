package com.colectiva.api.services;

import com.colectiva.api.models.Dock;
import com.colectiva.api.models.Itinerary;
import com.colectiva.api.models.Stopover;
import com.colectiva.api.models.dto.CopyDirection;
import com.colectiva.api.models.dto.CopyStopoversRequest;
import com.colectiva.api.repositories.StopoverRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StopoverServiceTest {
    private final StopoverRepository repository = mock(StopoverRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final StopoverService service = new StopoverService();
    private final Itinerary target = new Itinerary();

    StopoverServiceTest() {
        ReflectionTestUtils.setField(service, "stopoverRepository", repository);
        ReflectionTestUtils.setField(service, "entityManager", entityManager);
        when(entityManager.getReference(Itinerary.class, 2L)).thenReturn(target);
    }

    @Test
    void copiesFromInclusiveBoundaryAndAllowsDuplicateStops() {
        Dock dock = new Dock();
        when(repository.findByItineraryIdAndDistanceGreaterThanEqual(1L, 100))
                .thenReturn(List.of(stop(dock, 100), stop(dock, 100)));

        assertEquals(2, service.copyStopovers(request(CopyDirection.FROM, 10)));

        verify(repository).saveAll(argThat(values -> {
            List<Stopover> copies = new ArrayList<>();
            values.forEach(copies::add);
            return copies.size() == 2 && copies.stream().allMatch(copy ->
                    copy.getDistance() == 110 && copy.getItinerary() == target && copy.getDock() == dock);
        }));
    }

    @Test
    void copiesToInclusiveBoundaryWithNegativeOffsetDownToZero() {
        when(repository.findByItineraryIdAndDistanceLessThanEqual(1L, 100))
                .thenReturn(List.of(stop(new Dock(), 100)));
        assertEquals(1, service.copyStopovers(request(CopyDirection.TO, -100)));
        verify(repository).saveAll(argThat(copies -> copies.iterator().next().getDistance() == 0));
    }

    @Test
    void rejectsNegativeAndOverflowingDistancesBeforeSavingAnyCopy() {
        when(repository.findByItineraryIdAndDistanceGreaterThanEqual(1L, 100))
                .thenReturn(List.of(stop(new Dock(), 100), stop(new Dock(), 10)));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.copyStopovers(request(CopyDirection.FROM, -20)));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(repository, never()).saveAll(any());

        when(repository.findByItineraryIdAndDistanceGreaterThanEqual(1L, 100))
                .thenReturn(List.of(stop(new Dock(), Integer.MAX_VALUE)));
        assertThrows(ResponseStatusException.class, () -> service.copyStopovers(request(CopyDirection.FROM, 1)));
        verify(repository, never()).saveAll(any());
    }

    private Stopover stop(Dock dock, int distance) {
        Stopover stopover = new Stopover();
        stopover.setDock(dock);
        stopover.setDistance(distance);
        return stopover;
    }

    private CopyStopoversRequest request(CopyDirection direction, int offset) {
        CopyStopoversRequest request = new CopyStopoversRequest();
        request.setSourceItineraryId(1L);
        request.setTargetItineraryId(2L);
        request.setReferenceDistance(100);
        request.setDirection(direction);
        request.setDistanceOffset(offset);
        return request;
    }
}
