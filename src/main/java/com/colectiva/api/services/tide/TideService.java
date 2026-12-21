package com.colectiva.api.services.tide;

import com.colectiva.api.models.tide.NetworkSource;
import com.colectiva.api.models.tide.NetworkStation;
import com.colectiva.api.models.tide.StationsToSync;
import com.colectiva.api.models.tide.Tide;
import com.colectiva.api.models.tide.dto.InaNetworksResponse;
import com.colectiva.api.models.tide.dto.InaStationsResponse;
import com.colectiva.api.models.tide.dto.InaTideResponse;
import com.colectiva.api.models.tide.dto.TideDto;
import com.colectiva.api.repositories.tide.NetworkSourceRepository;
import com.colectiva.api.repositories.tide.NetworkStationRepository;
import com.colectiva.api.repositories.tide.StationsToSyncRepository;
import com.colectiva.api.repositories.tide.TideRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.sql.Timestamp;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TideService {
    private static final Logger log = LoggerFactory.getLogger(TideService.class);

    private final RestClient restClient = RestClient.create();
    private final NetworkSourceRepository networkSourceRepository;
    private final NetworkStationRepository networkStationRepository;
    private final TideRepository tideRepository;
    private final StationsToSyncRepository stationsToSyncRepository;
    private final TransactionTemplate transactions;

    @Autowired
    public TideService(NetworkSourceRepository networkSourceRepository, NetworkStationRepository networkStationRepository,
                       TideRepository tideRepository, StationsToSyncRepository stationsToSyncRepository,
                       @Qualifier("transactionManager") PlatformTransactionManager transactionManager) {
        this.networkSourceRepository = networkSourceRepository;
        this.networkStationRepository = networkStationRepository;
        this.tideRepository = tideRepository;
        this.stationsToSyncRepository = stationsToSyncRepository;
        this.transactions = new TransactionTemplate(transactionManager);
    }

    // @Scheduled(cron = "0 0 0 * * MON")
    public void fetchAndSaveNetworkSourceData() {
        String url = "https://alerta.ina.gob.ar/pub/datos/redes&format=json";

        InaNetworksResponse response = restClient.get()
                .uri(url)
                .retrieve()
                .body(InaNetworksResponse.class);

        if (response != null && response.data() != null) {
            List<NetworkSource> entities = response.data().stream().map(dto -> {
                NetworkSource entity = new NetworkSource();
                entity.setId(dto.id());
                entity.setName(dto.name());
                return entity;
            }).toList();

            networkSourceRepository.saveAll(entities);
        }
    }

    // @Scheduled(cron = "0 0 1 * * MON")
    public void fetchAndSaveStationsData() {
        String url = "https://alerta.ina.gob.ar/pub/datos/estaciones&type=H&format=json";

        InaStationsResponse response = restClient.get()
                .uri(url)
                .retrieve()
                .body(InaStationsResponse.class);

        if (response != null && response.data() != null) {
            List<NetworkStation> entities = response.data().stream().map(dto -> {
                var red = new NetworkSource();
                red.setId(dto.redesId());
                NetworkStation entity = new NetworkStation();
                entity.setId(dto.siteCode());
                entity.setName(dto.nombre());
                entity.setRiver(dto.rio());
                entity.setLatitude(dto.lat());
                entity.setLongitude(dto.lon());
                entity.setSource(red);
                entity.setWarningLevel(dto.nivelDeAlerta());
                entity.setEvacuationLevel(dto.nivelDeEvacuacion());
                entity.setLowTideLevel(dto.nivelDeAguasBajas());
                return entity;
            }).toList();

            networkStationRepository.saveAll(entities);
        }
    }

    @Scheduled(cron = "0 50 * * * *")
    public void fetchObservedTide() {
        String today = LocalDate.now().toString();
        String tomorrow = LocalDate.now().plusDays(1).toString();
        List<StationsToSync> activeSyncs = stationsToSyncRepository.findBySyncTrue();

        for (StationsToSync syncRecord : activeSyncs) {
            NetworkStation station = syncRecord.getStation();
            try {
                String url = String.format("https://alerta.ina.gob.ar/pub/datos/datos&timeStart=%s&timeEnd=%s&siteCode=%d&varId=2&format=json",
                        today, tomorrow, station.getId());
                log.debug("Consultando INA: {}", url);

                InaTideResponse response = restClient.get().uri(url).retrieve().body(InaTideResponse.class);

                if (response != null && response.data() != null) {
                    List<Tide> tides = response.data().stream()
                            .map(dto -> mapToEntity(dto, false, station)) // Pasamos la estación
                            .toList();
                    tideRepository.saveAll(tides);
                }
            } catch (Exception e) {
                log.error("No se pudieron obtener datos observados para la estación {}", station.getId(), e);
            }
        }
    }

    @Scheduled(cron = "0 0 1 * * *")
    public void fetchForecastTide() {
        List<StationsToSync> activeSyncs = stationsToSyncRepository.findBySyncTrue();
        LocalDate todayDate = LocalDate.now();
        LocalDate dayAfterTomorrowDate = todayDate.plusDays(7);

        String today = todayDate.toString();
        String dayAfterTomorrow = dayAfterTomorrowDate.toString();

        // Rango completo de timestamps para cubrir desde las 00:00 del primer día hasta las 23:59:59 del último
        Timestamp rangeStart = Timestamp.valueOf(todayDate.atStartOfDay());
        Timestamp rangeEnd = Timestamp.valueOf(dayAfterTomorrowDate.atTime(23, 59, 59));

        for (StationsToSync syncRecord : activeSyncs) {
            NetworkStation station = syncRecord.getStation();
            try {
                String url = String.format("https://alerta.ina.gob.ar/pub/datos/datosProno&timeStart=%s&timeEnd=%s&calId=%d&all=false&siteCode=%d&varId=2&format=json",
                        today, dayAfterTomorrow, station.getCalId(), station.getId());
                log.debug("Consultando INA: {}", url);

                InaTideResponse response = restClient.get().uri(url).retrieve().body(InaTideResponse.class);

                if (response != null && response.data() != null) {
                    List<Tide> tides = response.data().stream()
                            .collect(Collectors.toMap(
                                    TideDto::timestart,
                                    dto -> dto,
                                    (existing, replacement) -> existing
                            ))
                            .values().stream()
                            .map(dto -> mapToEntity(dto, true, station))
                            .toList();
                    // Borrado y guardado en una sola transacción: si falla el guardado
                    // se conserva el pronóstico anterior.
                    transactions.executeWithoutResult(status -> {
                        tideRepository.deleteByStationIdAndForecastTrueAndStartBetween(
                                station.getId(), rangeStart, rangeEnd);
                        tideRepository.saveAll(tides);
                    });
                }
            } catch (Exception e) {
                log.error("No se pudieron obtener pronósticos para la estación {}", station.getId(), e);
            }
        }
    }

    private Tide mapToEntity(TideDto dto, boolean isForecast, NetworkStation station) {
        Tide tide = new Tide();
        tide.setId((isForecast ? "F" : "O") + "-" + String.valueOf(dto.id()));
        tide.setStart(Timestamp.valueOf(dto.timestart().replace("T", " ")));
        tide.setEnd(Timestamp.valueOf(dto.timeend().replace("T", " ")));
        tide.setValue(dto.valor());
        tide.setForecast(isForecast);
        tide.setLastRetrieved(new Timestamp(System.currentTimeMillis()));

        tide.setStation(station);

        return tide;
    }


    @EventListener(ApplicationReadyEvent.class)
    public void runOnStartup() {
        /* fetchAndSaveNetworkSourceData();
        fetchAndSaveStationsData(); // */
        fetchObservedTide();
        fetchForecastTide(); //*/
    }

}
