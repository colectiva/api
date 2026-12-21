package com.colectiva.api.services.tide;

import com.colectiva.api.models.tide.NetworkStation;
import com.colectiva.api.models.tide.StationsToSync;
import com.colectiva.api.models.tide.Tide;
import com.colectiva.api.models.tide.dto.InaTideResponse;
import com.colectiva.api.models.tide.dto.TideDto;
import com.colectiva.api.repositories.tide.NetworkSourceRepository;
import com.colectiva.api.repositories.tide.NetworkStationRepository;
import com.colectiva.api.repositories.tide.StationsToSyncRepository;
import com.colectiva.api.repositories.tide.TideRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TideServiceTest {
    private final TideRepository tides = mock(TideRepository.class);
    private final StationsToSyncRepository syncs = mock(StationsToSyncRepository.class);
    private final RestClient client = mock(RestClient.class, RETURNS_DEEP_STUBS);
    private final PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
    private final TideService service = new TideService(mock(NetworkSourceRepository.class),
            mock(NetworkStationRepository.class), tides, syncs, transactionManager);

    TideServiceTest() {
        ReflectionTestUtils.setField(service, "restClient", client);
    }

    @Test
    void observedDataIsMappedToStationWithoutDeletingForecasts() {
        NetworkStation station = station(42L);
        when(syncs.findBySyncTrue()).thenReturn(List.of(sync(station)));
        when(client.get().uri(anyString()).retrieve().body(InaTideResponse.class))
                .thenReturn(new InaTideResponse(List.of(tide(10L, "2026-11-06T08:00:00", 1.5))));

        service.fetchObservedTide();

        verify(tides).saveAll(argThat(values -> {
            List<Tide> saved = toList(values);
            return saved.size() == 1 && saved.getFirst().getId().equals("O-10")
                    && saved.getFirst().getValue().equals(1.5) && !saved.getFirst().isForecast()
                    && saved.getFirst().getStation() == station
                    && saved.getFirst().getStart().toLocalDateTime().getHour() == 8;
        }));
        verify(tides, never()).deleteByStationIdAndForecastTrueAndStartBetween(anyLong(), any(), any());
    }

    @Test
    void forecastsAreDeduplicatedAndReplaceOnlyTheSelectedStationsWindow() {
        NetworkStation station = station(42L);
        when(syncs.findBySyncTrue()).thenReturn(List.of(sync(station)));
        when(client.get().uri(anyString()).retrieve().body(InaTideResponse.class)).thenReturn(
                new InaTideResponse(List.of(tide(10L, "2026-11-06T08:00:00", 1.5),
                        tide(11L, "2026-11-06T08:00:00", 9.0),
                        tide(12L, "2026-11-06T09:00:00", 2.0))));

        service.fetchForecastTide();

        verify(tides).deleteByStationIdAndForecastTrueAndStartBetween(eq(42L), any(), any());
        verify(tides).saveAll(argThat(values -> {
            List<Tide> saved = toList(values);
            return saved.size() == 2 && saved.stream().allMatch(Tide::isForecast)
                    && saved.stream().allMatch(t -> t.getStation() == station)
                    && saved.stream().anyMatch(t -> t.getId().equals("F-10") && t.getValue().equals(1.5))
                    && saved.stream().anyMatch(t -> t.getId().equals("F-12"));
        }));
    }

    @Test
    void failedStationDoesNotPreventFollowingStationsFromBeingProcessed() {
        NetworkStation first = station(1L);
        NetworkStation second = station(2L);
        when(syncs.findBySyncTrue()).thenReturn(List.of(sync(first), sync(second)));
        when(client.get().uri(anyString()).retrieve().body(InaTideResponse.class))
                .thenThrow(new IllegalStateException("simulated failure"))
                .thenReturn(new InaTideResponse(List.of(tide(12L, "2026-11-06T09:00:00", 2.0))));

        service.fetchObservedTide();

        verify(tides).saveAll(argThat(values -> {
            List<Tide> saved = toList(values);
            return saved.size() == 1 && saved.getFirst().getStation() == second;
        }));
    }

    @Test
    void forecastDeleteAndSaveRunInOneTransactionThatRollsBackOnFailure() {
        NetworkStation station = station(42L);
        when(syncs.findBySyncTrue()).thenReturn(List.of(sync(station)));
        when(client.get().uri(anyString()).retrieve().body(InaTideResponse.class)).thenReturn(
                new InaTideResponse(List.of(tide(10L, "2026-11-06T08:00:00", 1.5))));
        TransactionStatus status = mock(TransactionStatus.class);
        when(transactionManager.getTransaction(any())).thenReturn(status);
        when(tides.saveAll(anyIterable())).thenThrow(new IllegalStateException("simulated failure"));

        assertDoesNotThrow(service::fetchForecastTide);

        var order = inOrder(transactionManager, tides);
        order.verify(transactionManager).getTransaction(any());
        order.verify(tides).deleteByStationIdAndForecastTrueAndStartBetween(eq(42L), any(), any());
        order.verify(tides).saveAll(anyIterable());
        order.verify(transactionManager).rollback(status);
        verify(transactionManager, never()).commit(any());
    }

    private List<Tide> toList(Iterable<Tide> values) {
        List<Tide> result = new ArrayList<>();
        values.forEach(result::add);
        return result;
    }

    private NetworkStation station(long id) {
        NetworkStation station = new NetworkStation();
        station.setId(id);
        return station;
    }

    private StationsToSync sync(NetworkStation station) {
        StationsToSync record = new StationsToSync();
        record.setStation(station);
        return record;
    }

    private TideDto tide(long id, String start, double value) {
        return new TideDto(id, start, start, value);
    }
}
