package com.colectiva.api.services.geo.foundations.nodes.impl;

import com.colectiva.api.models.geo.foundations.nodes.Point;
import com.colectiva.api.repositories.geo.foundations.nodes.PointRepository;
import com.colectiva.api.services.geo.maps.ViaService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class PointServiceImplTest {

    private static final String SIGNATURE = "test-signature";
    private static final List<EndpointCase> ENDPOINT_CASES = List.of(
            new EndpointCase(false, true),
            new EndpointCase(true, false),
            new EndpointCase(true, true),
            new EndpointCase(false, false)
    );

    @Test
    void bulkLoadCreatesWalkableEdgesForAllEndpointCombinationsAndViaVariants() {
        for (EndpointCase endpoints : ENDPOINT_CASES) {
            for (String via : new String[]{"tnet-via", null}) {
                assertCreatesEdge("walkable", endpoints, via, null);
            }
        }
    }

    @Test
    void bulkLoadCreatesNavigableEdgesForAllEndpointCombinationsAndViaVariants() {
        for (EndpointCase endpoints : ENDPOINT_CASES) {
            for (String via : new String[]{"tnet-via", null}) {
                assertCreatesEdge("navigable", endpoints, via, null);
            }
        }
    }

    @Test
    void bulkLoadCreatesServiceableEdgesForAllEndpointCombinationsAndViaAndRouteVariants() {
        for (EndpointCase endpoints : ENDPOINT_CASES) {
            for (String via : new String[]{"tnet-via", null}) {
                for (String route : new String[]{"route-1", null}) {
                    assertCreatesEdge("serviceable", endpoints, via, route);
                }
            }
        }
    }

    @Test
    void bulkLoadSkipsEdgesWithoutNegativeIdsAndPreservesExistingEndpoints() {
        PointRepository pointRepository = mock(PointRepository.class);
        when(pointRepository.findPointsByIdsWithoutRelationships(anyList())).thenReturn(List.of());
        PointServiceImpl service = new PointServiceImpl(pointRepository, mock(ViaService.class));
        NetworkLoadRequest request = new NetworkLoadRequest(
                "tnet",
                "network",
                SIGNATURE,
                null,
                List.of(),
                List.of(
                        new NetworkLoadRequest.EdgeDto(55L, 101L, 202L, "walkable", "old-via", 12.0, null, null, 0),
                        new NetworkLoadRequest.EdgeDto(null, 101L, 202L, "walkable", "missing-id", 12.0, null, null, 0)
                )
        );

        service.bulkLoad(request);

        verify(pointRepository).deleteBySignatureExceptIds(eq(SIGNATURE),
                argThat(ids -> ids.size() == 2 && ids.containsAll(List.of(101L, 202L))));
        verify(pointRepository).findPointsByIdsWithoutRelationships(
                argThat(ids -> ids.size() == 2 && ids.containsAll(List.of(101L, 202L))));
        verifyNoMoreInteractions(pointRepository);
    }

    private void assertCreatesEdge(String type, EndpointCase endpoints, String via, String route) {
        PointRepository pointRepository = mock(PointRepository.class);
        AtomicLong nextPointId = new AtomicLong(1000L);
        when(pointRepository.save(any(Point.class))).thenAnswer(invocation -> {
            Point point = invocation.getArgument(0);
            point.setId(nextPointId.getAndIncrement());
            return point;
        });
        when(pointRepository.findPointsByIdsWithoutRelationships(anyList())).thenReturn(List.of());

        List<NetworkLoadRequest.NodeDto> nodes = new ArrayList<>();
        if (endpoints.originNew()) {
            nodes.add(new NetworkLoadRequest.NodeDto(-1L, 10.0, 20.0));
        }
        if (endpoints.targetNew()) {
            nodes.add(new NetworkLoadRequest.NodeDto(-2L, 30.0, 40.0));
        }

        long requestedOriginId = endpoints.originNew() ? -1L : 101L;
        long requestedTargetId = endpoints.targetNew() ? -2L : 202L;
        NetworkLoadRequest request = new NetworkLoadRequest(
                "tnet",
                "network",
                SIGNATURE,
                route,
                nodes,
                List.of(new NetworkLoadRequest.EdgeDto(
                        -10L, requestedOriginId, requestedTargetId, type, via, 12.5, 3.25, 7, 4
                ))
        );

        PointServiceImpl service = new PointServiceImpl(pointRepository, mock(ViaService.class));
        assertEquals(List.of(), service.bulkLoad(request));

        long expectedOriginId = endpoints.originNew() ? 1000L : 101L;
        long expectedTargetId = endpoints.targetNew()
                ? (endpoints.originNew() ? 1001L : 1000L)
                : 202L;
        List<Long> existingIds = new ArrayList<>();
        if (!endpoints.originNew()) {
            existingIds.add(101L);
        }
        if (!endpoints.targetNew()) {
            existingIds.add(202L);
        }

        verify(pointRepository).deleteBySignatureExceptIds(eq(SIGNATURE),
                argThat(ids -> ids.size() == existingIds.size() && ids.containsAll(existingIds)));
        if (!nodes.isEmpty()) {
            ArgumentCaptor<Point> savedPoints = ArgumentCaptor.forClass(Point.class);
            verify(pointRepository, times(nodes.size())).save(savedPoints.capture());
            assertSavedPointCoordinates(savedPoints.getAllValues(), endpoints);
        } else {
            verify(pointRepository, never()).save(any(Point.class));
        }

        switch (type) {
            case "walkable" ->
                    verify(pointRepository).createWalkable(expectedOriginId, expectedTargetId, 12.5, via);
            case "navigable" ->
                    verify(pointRepository).createNavigable(expectedOriginId, expectedTargetId, 12.5, 3.25, 7, via);
            case "serviceable" -> {
                    verify(pointRepository).hasServiceableSequence(route, 4);
                    verify(pointRepository).createServiceable(expectedOriginId, expectedTargetId, 12.5, via, route, 4);
            }
            default -> throw new IllegalArgumentException("Unexpected edge type: " + type);
        }

        List<Long> expectedLoadedIds = List.of(expectedOriginId, expectedTargetId);
        verify(pointRepository).findPointsByIdsWithoutRelationships(argThat(ids ->
                ids.size() == expectedLoadedIds.size() && ids.containsAll(expectedLoadedIds)));
        verifyNoMoreInteractions(pointRepository);
    }

    @Test
    void bulkLoadRejectsDuplicateServiceableSequencesWithinRoute() {
        PointRepository pointRepository = mock(PointRepository.class);
        when(pointRepository.findPointsByIdsWithoutRelationships(anyList())).thenReturn(List.of());
        PointServiceImpl service = new PointServiceImpl(pointRepository, mock(ViaService.class));
        NetworkLoadRequest request = new NetworkLoadRequest(
                "tnet",
                "network",
                SIGNATURE,
                "route-1",
                List.of(),
                List.of(
                        new NetworkLoadRequest.EdgeDto(-10L, 101L, 202L, "serviceable", null, 12.0, null, null, 3),
                        new NetworkLoadRequest.EdgeDto(-11L, 202L, 303L, "serviceable", null, 12.0, null, null, 3)
                )
        );

        assertThrows(IllegalArgumentException.class, () -> service.bulkLoad(request));

        verify(pointRepository).deleteBySignatureExceptIds(eq(SIGNATURE),
                argThat(ids -> ids.size() == 3 && ids.containsAll(List.of(101L, 202L, 303L))));
        verify(pointRepository).hasServiceableSequence("route-1", 3);
        verifyNoMoreInteractions(pointRepository);
    }

    @Test
    void bulkLoadAppliesRootRouteIdToAllServiceableEdges() {
        PointRepository pointRepository = mock(PointRepository.class);
        when(pointRepository.findPointsByIdsWithoutRelationships(anyList())).thenReturn(List.of());
        PointServiceImpl service = new PointServiceImpl(pointRepository, mock(ViaService.class));
        NetworkLoadRequest request = new NetworkLoadRequest(
                "tnet",
                "network",
                SIGNATURE,
                "9",
                List.of(),
                List.of(
                        new NetworkLoadRequest.EdgeDto(-10L, 101L, 202L, "serviceable", null, 12.0, null, null, 1001),
                        new NetworkLoadRequest.EdgeDto(-11L, 202L, 303L, "serviceable", null, 13.0, null, null, 1002)
                )
        );

        service.bulkLoad(request);

        verify(pointRepository).hasServiceableSequence("9", 1001);
        verify(pointRepository).hasServiceableSequence("9", 1002);
        verify(pointRepository).createServiceable(101L, 202L, 12.0, null, "9", 1001);
        verify(pointRepository).createServiceable(202L, 303L, 13.0, null, "9", 1002);
    }

    @Test
    void bulkLoadRejectsServiceableSequenceAlreadyInRepository() {
        PointRepository repository = mock(PointRepository.class);
        when(repository.hasServiceableSequence("route-1", 3)).thenReturn(true);
        PointServiceImpl service = new PointServiceImpl(repository, mock(ViaService.class));
        NetworkLoadRequest request = new NetworkLoadRequest(
                "tnet", "network", null, "route-1", List.of(),
                List.of(new NetworkLoadRequest.EdgeDto(-10L, 101L, 202L,
                        "serviceable", null, 12.0, null, null, 3)));

        assertThrows(IllegalArgumentException.class, () -> service.bulkLoad(request));
        verify(repository, never()).createServiceable(any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyInt());
        verify(repository, never()).deleteBySignatureExceptIds(any(), anyList());
    }

    @Test
    void bulkLoadRejectsMissingTemporaryServiceableEndpoint() {
        PointRepository repository = mock(PointRepository.class);
        PointServiceImpl service = new PointServiceImpl(repository, mock(ViaService.class));
        NetworkLoadRequest request = new NetworkLoadRequest(
                "tnet", "network", null, "route-1", List.of(),
                List.of(new NetworkLoadRequest.EdgeDto(-10L, -1L, 202L,
                        "serviceable", null, 12.0, null, null, 3)));

        assertThrows(IllegalArgumentException.class, () -> service.bulkLoad(request));
        verify(repository, never()).createServiceable(any(), any(), any(), any(), any(), org.mockito.ArgumentMatchers.anyInt());
    }

    private void assertSavedPointCoordinates(List<Point> savedPoints, EndpointCase endpoints) {
        int nextIndex = 0;
        if (endpoints.originNew()) {
            Point origin = savedPoints.get(nextIndex++);
            assertEquals(10.0, origin.getLatitude());
            assertEquals(20.0, origin.getLongitude());
            assertEquals(SIGNATURE, origin.getSignature());
        }
        if (endpoints.targetNew()) {
            Point target = savedPoints.get(nextIndex);
            assertEquals(30.0, target.getLatitude());
            assertEquals(40.0, target.getLongitude());
            assertEquals(SIGNATURE, target.getSignature());
        }
    }

    private record EndpointCase(boolean originNew, boolean targetNew) {}
}
